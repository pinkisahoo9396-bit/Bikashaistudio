package com.example.ui.screens

import java.util.Locale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.agents.QualityControlStatus
import com.example.data.local.*
import com.example.director.*
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

@Composable
fun PlannerAndLocksTab(
    viewModel: CinemaStudioViewModel,
    plan: AutonomousProductionPlan?,
    approvals: List<CreativeAssetApprovalEntity>,
    isBusy: Boolean
) {
    val activeProject by viewModel.activeProject.collectAsState()
    var movieTitle by remember(plan?.movieTitle) { mutableStateOf(plan?.movieTitle ?: activeProject.title) }
    var storyConcept by remember(plan?.storyConcept) { mutableStateOf(plan?.storyConcept ?: activeProject.synopsis) }
    var genre by remember(plan?.genre) { mutableStateOf(plan?.genre ?: activeProject.genre) }
    var language by remember(plan?.language) { mutableStateOf(plan?.language ?: activeProject.language) }
    var durationStr by remember(plan?.targetDurationMinutes) { mutableStateOf((plan?.targetDurationMinutes ?: 60).toString()) }
    var visualStyle by remember(plan?.visualStyle) { mutableStateOf(plan?.visualStyle ?: activeProject.visualStyle) }
    var leadCharName by remember { mutableStateOf("PROTAGONIST") }
    var charRefUri by remember { mutableStateOf<String?>(null) }
    var preferredVideoProvider by remember(plan?.preferredVideoProviderId) {
        mutableStateOf(plan?.preferredVideoProviderId ?: "google-veo")
    }
    var outputQuality by remember(plan?.outputQuality) {
        mutableStateOf(plan?.outputQuality ?: "1080p Cinema Master")
    }

    var editingScene by remember { mutableStateOf<EditableSceneSpec?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) charRefUri = uri.toString()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Module 1: Director Input Form
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("MODULE 1 & 2: DIRECTOR BRIEF & PLANNER", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)

                OutlinedTextField(
                    value = movieTitle,
                    onValueChange = { movieTitle = it },
                    label = { Text("Movie Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("p10_title_input")
                )
                OutlinedTextField(
                    value = storyConcept,
                    onValueChange = { storyConcept = it },
                    label = { Text("Story Concept") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("p10_concept_input")
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = genre,
                        onValueChange = { genre = it },
                        label = { Text("Genre") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = language,
                        onValueChange = { language = it },
                        label = { Text("Language") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationStr,
                        onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Duration (min)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = visualStyle,
                        onValueChange = { visualStyle = it },
                        label = { Text("Visual Style") },
                        singleLine = true,
                        modifier = Modifier.weight(1.5f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = leadCharName,
                        onValueChange = { leadCharName = it },
                        label = { Text("Lead Character") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("p10_pick_char_ref_btn")
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = "Pick Reference Image", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (charRefUri == null) "Ref Photo" else "Photo Set", fontSize = 11.sp)
                    }
                }

                // Provider & Quality selectors
                Text("Preferred Video Provider", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("google-veo", "seedance-video", "runway-gen3", "standalone-seedance-original").forEach { pid ->
                        FilterChip(
                            selected = preferredVideoProvider == pid,
                            onClick = { preferredVideoProvider = pid },
                            label = { Text(pid, fontSize = 10.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("720p Quick Cut", "1080p Cinema Master", "4K UHD Master").forEach { q ->
                        FilterChip(
                            selected = outputQuality == q,
                            onClick = { outputQuality = q },
                            label = { Text(q, fontSize = 10.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        viewModel.formulatePhase10Plan(
                            movieTitle = movieTitle.ifBlank { "Untitled Film" },
                            storyConcept = storyConcept.ifBlank { "An epic cinematic journey." },
                            genre = genre.ifBlank { "Drama" },
                            language = language.ifBlank { "English" },
                            targetDurationMinutes = durationStr.toIntOrNull()?.coerceIn(5, 240) ?: 60,
                            visualStyle = visualStyle,
                            preferredVideoProviderId = preferredVideoProvider,
                            outputQuality = outputQuality,
                            characters = listOf(
                                DirectorCharacterInput(
                                    name = leadCharName.ifBlank { "PROTAGONIST" },
                                    roleType = "PROTAGONIST",
                                    referenceImageUri = charRefUri
                                )
                            )
                        )
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("p10_formulate_plan_btn")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = StudioBackground)
                    Spacer(Modifier.width(6.dp))
                    Text("Formulate Editable Production Plan", color = StudioBackground, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Editable Plan + Approval Controls
        if (plan != null) {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (plan.isLocked) CinemaGold else StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PLAN STATUS: ${plan.status}", color = if (plan.isLocked) CinemaGold else NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            Text(plan.aiSourceNote.ifBlank { "Plan Ready" }, color = TextSecondary, fontSize = 10.sp)
                        }
                        Text(
                            text = plan.workloadEstimate.estimatedCostUsd?.let { "Est $${String.format(Locale.US, "%.2f", it)}" } ?: "Pricing N/A",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text("Logline: ${plan.logline}", color = TextPrimary, fontSize = 11.sp)
                    Text(
                        "Assets: ${plan.workloadEstimate.totalScenes} Scenes • ${plan.workloadEstimate.totalImageAssets} Images • ${plan.workloadEstimate.totalVideoClips} Videos • ${plan.workloadEstimate.totalDialogueAudio} Dialogue • ${plan.workloadEstimate.totalMusicCues} Music • ${plan.workloadEstimate.totalVfxShots} VFX",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { viewModel.approvePhase10Plan(lockPlan = false) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("p10_approve_plan_btn")
                        ) {
                            Text("Approve", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                if (plan.isLocked) viewModel.unlockPhase10Plan()
                                else viewModel.approvePhase10Plan(lockPlan = true)
                            },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("p10_toggle_lock_plan_btn")
                        ) {
                            Icon(if (plan.isLocked) Icons.Default.LockOpen else Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (plan.isLocked) "Unlock" else "Lock", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { viewModel.rejectPhase10Plan() },
                            enabled = !plan.isLocked,
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("p10_reject_plan_btn")
                        ) {
                            Text("Reject", color = CrimsonRed, fontSize = 11.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.formulatePhase10Plan(
                                movieTitle = movieTitle.ifBlank { "Untitled Film" },
                                storyConcept = storyConcept.ifBlank { "An epic cinematic journey." },
                                genre = genre.ifBlank { "Drama" },
                                language = language.ifBlank { "English" },
                                targetDurationMinutes = durationStr.toIntOrNull()?.coerceIn(5, 240) ?: 60,
                                visualStyle = visualStyle,
                                preferredVideoProviderId = preferredVideoProvider,
                                outputQuality = outputQuality,
                                characters = listOf(
                                    DirectorCharacterInput(
                                        name = leadCharName.ifBlank { "PROTAGONIST" },
                                        roleType = "PROTAGONIST",
                                        referenceImageUri = charRefUri
                                    )
                                )
                            )
                        },
                        enabled = !isBusy && !plan.isLocked,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("p10_regenerate_plan_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Regenerate Plan", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (plan.isLocked) "Unlock Plan Before Regenerating" else "Regenerate Draft Plan",
                            fontSize = 11.sp
                        )
                    }

                    HorizontalDivider(color = StudioCardBorder)

                    plan.scenes.forEach { sc ->
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Scene ${sc.sceneNumber}: ${sc.title}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("${sc.locationName} • ${sc.estimatedSeconds}s", color = CinemaGold, fontSize = 10.sp)
                                    Text(sc.description, color = TextSecondary, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    onClick = { editingScene = sc },
                                    enabled = !plan.isLocked,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Scene ${sc.sceneNumber}", tint = if (plan.isLocked) TextMuted else CinemaGold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Module 12: 8 Creative Domain Approvals & Locks
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MODULE 12: CREATIVE APPROVALS & LOCKS", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Text("Locked domains cannot be overwritten by autonomous AI pipelines or script polish.", color = TextSecondary, fontSize = 10.sp)
                CreativeDomain.values().forEach { domain ->
                    val record = approvals.find { it.assetCategory == domain.name }
                    val isApproved = record?.approvalStatus == "APPROVED" || record?.isLocked == true
                    val isLocked = record?.isLocked == true
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(domain.label, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = record?.approvalStatus ?: "DRAFT",
                                    color = if (isLocked) CinemaGold else if (isApproved) NeonEmerald else TextMuted,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = { viewModel.setCreativeDomainControl(domain, approved = !isApproved, locked = isLocked) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(if (isApproved) "Approved" else "Approve", color = if (isApproved) NeonEmerald else TextPrimary, fontSize = 10.sp)
                                }
                                IconButton(
                                    onClick = { viewModel.setCreativeDomainControl(domain, approved = true, locked = !isLocked) },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("lock_domain_${domain.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                        contentDescription = "Toggle Lock ${domain.label}",
                                        tint = if (isLocked) CinemaGold else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingScene?.let { sc ->
        var editTitle by remember { mutableStateOf(sc.title) }
        var editLoc by remember { mutableStateOf(sc.locationName) }
        var editDesc by remember { mutableStateOf(sc.description) }
        AlertDialog(
            onDismissRequest = { editingScene = null },
            title = { Text("Edit Scene #${sc.sceneNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text("Scene Title") })
                    OutlinedTextField(value = editLoc, onValueChange = { editLoc = it }, label = { Text("Location") })
                    OutlinedTextField(value = editDesc, onValueChange = { editDesc = it }, label = { Text("Description") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updatePhase10SceneSpec(sc.sceneNumber, editTitle, editLoc, editDesc)
                    editingScene = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingScene = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun SceneAndShotDirectorTab(
    viewModel: CinemaStudioViewModel,
    sceneOps: List<SceneOperationStateEntity>,
    shots: List<SceneShotSelectionEntity>,
    worldAudit: WorldConsistencyAudit?
) {
    val screenplayScenes by viewModel.currentScreenplayScenes.collectAsState()
    var selectedSceneNum by remember { mutableIntStateOf(1) }
    val sceneNumbers = remember(screenplayScenes, sceneOps) {
        (screenplayScenes.map { it.sceneNumber } + sceneOps.map { it.sceneNumber } + listOf(1))
            .distinct().sorted()
    }

    LaunchedEffect(selectedSceneNum) {
        viewModel.inspectSceneWorldReadiness(selectedSceneNum)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Scene selector strip
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            sceneNumbers.forEach { num ->
                FilterChip(
                    selected = selectedSceneNum == num,
                    onClick = { selectedSceneNum = num },
                    label = { Text("Scene $num", fontSize = 11.sp) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        // Module 5: Character & World Supervisor + Identity Disclaimer
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("MODULE 5: CHARACTER & WORLD SUPERVISOR", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    TextButton(
                        onClick = { viewModel.inspectSceneWorldReadiness(selectedSceneNum) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("Re-Audit", color = CyberCyan, fontSize = 10.sp) }
                }

                if (worldAudit != null) {
                    Surface(
                        color = AdyaNeonOrange.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AdyaNeonOrange.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("p10_identity_disclaimer_card")
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.production_identity_warning_title),
                                color = AdyaNeonOrange,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(worldAudit.identityPreservationDisclaimer, color = TextPrimary, fontSize = 10.sp)
                        }
                    }

                    Text("Passed Checks (${worldAudit.passedChecks.size}):", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    worldAudit.passedChecks.forEach { check ->
                        Text("✓ $check", color = TextSecondary, fontSize = 10.sp)
                    }

                    if (worldAudit.warnings.isNotEmpty()) {
                        Text("Continuity & Identity Warnings (${worldAudit.warnings.size}):", color = AdyaNeonOrange, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        worldAudit.warnings.forEach { w ->
                            Text("• [${w.severity} • ${w.domain}] ${w.message}", color = TextPrimary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        // Module 4: Intelligent Shot Selection (All 10 Shot Types)
        val sceneShots = shots.filter { it.sceneNumber == selectedSceneNum }.sortedBy { it.shotNumber }
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("MODULE 4: AI SHOT DIRECTOR (10 TYPES)", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    Button(
                        onClick = { viewModel.recommendShotsForScene(selectedSceneNum, forceRegenerateUnlocked = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("p10_recommend_shots_btn")
                    ) {
                        Text("Plan Shots", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (sceneShots.isEmpty()) {
                    Text("No shots recommended yet for Scene #$selectedSceneNum. Tap 'Plan Shots'.", color = TextSecondary, fontSize = 11.sp)
                } else {
                    sceneShots.forEach { shot ->
                        var expandedShotMenu by remember { mutableStateOf(false) }
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.5.dp, if (shot.isLocked) CinemaGold else StudioCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Shot #${shot.shotNumber}: ${shot.shotType}", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Row {
                                        IconButton(
                                            onClick = { viewModel.toggleShotApproval(selectedSceneNum, shot.shotNumber, !shot.isApproved) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Approve Shot", tint = if (shot.isApproved) NeonEmerald else TextMuted)
                                        }
                                        IconButton(
                                            onClick = { viewModel.toggleShotLock(selectedSceneNum, shot.shotNumber, !shot.isLocked) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(if (shot.isLocked) Icons.Default.Lock else Icons.Default.LockOpen, contentDescription = "Lock Shot", tint = if (shot.isLocked) CinemaGold else TextSecondary)
                                        }
                                    }
                                }
                                Text("${shot.lensSpec} • ${shot.cameraMovement} • ${shot.pacingSeconds}s", color = CyberCyan, fontSize = 10.sp)
                                Text(shot.dramaticJustification, color = TextPrimary, fontSize = 10.sp)
                                Text("Continuity: ${shot.visualContinuityNote}", color = TextSecondary, fontSize = 9.sp)

                                Box {
                                    OutlinedButton(
                                        onClick = { expandedShotMenu = true },
                                        enabled = !shot.isLocked,
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text(if (shot.isLocked) "Shot Locked" else "Change Shot Type", fontSize = 10.sp)
                                    }
                                    DropdownMenu(expanded = expandedShotMenu, onDismissRequest = { expandedShotMenu = false }) {
                                        ShotType.values().forEach { typeOption ->
                                            DropdownMenuItem(
                                                text = { Text("${typeOption.displayName} (${typeOption.defaultLens})", fontSize = 11.sp) },
                                                onClick = {
                                                    viewModel.updateShotType(selectedSceneNum, shot.shotNumber, typeOption)
                                                    expandedShotMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Module 3: 13 Independent Scene Operations
        val opsForScene = sceneOps.filter { it.sceneNumber == selectedSceneNum }.sortedBy { it.operationIndex }
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("MODULE 3: 13-STEP SCENE DIRECTOR", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = { viewModel.approveScenePipeline(selectedSceneNum) },
                            enabled = opsForScene.none { it.isLocked },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("p10_approve_scene_btn")
                        ) { Text("Approve", color = NeonEmerald, fontSize = 10.sp) }
                        TextButton(
                            onClick = { viewModel.rejectScenePipeline(selectedSceneNum) },
                            enabled = opsForScene.none { it.isLocked },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("p10_reject_scene_btn")
                        ) { Text("Reject", color = CrimsonRed, fontSize = 10.sp) }
                        TextButton(
                            onClick = { viewModel.toggleSceneOperationsLock(selectedSceneNum, opsForScene.none { it.isLocked }) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("p10_lock_scene_btn")
                        ) { Text(if (opsForScene.any { it.isLocked }) "Unlock" else "Lock", color = CinemaGold, fontSize = 10.sp) }
                    }
                }

                SceneOperationType.values().forEach { opType ->
                    val state = opsForScene.find { it.operationIndex == opType.index }
                    val status = state?.status ?: "PENDING"
                    val statusColor = when (status) {
                        "COMPLETED" -> NeonEmerald
                        "FAILED" -> CrimsonRed
                        "WAITING_APPROVAL" -> CinemaGold
                        "LOCKED" -> CyberCyan
                        else -> TextMuted
                    }
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${opType.index}. ${opType.label}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(status, color = statusColor, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                val detail = state?.errorMessage ?: state?.outputSummary.orEmpty()
                                if (detail.isNotBlank()) {
                                    Text(detail, color = if (status == "FAILED") CrimsonRed else TextSecondary, fontSize = 9.sp)
                                }
                            }
                            if (status == "FAILED") {
                                Button(
                                    onClick = { viewModel.retrySceneOperation(selectedSceneNum, opType.index) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AdyaNeonOrange),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Retry", fontSize = 10.sp) }
                            } else {
                                OutlinedButton(
                                    onClick = { viewModel.runSceneOperation(selectedSceneNum, opType) },
                                    enabled = state?.isLocked != true,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Run", fontSize = 10.sp) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DagQueueAndRecoveryTab(
    viewModel: CinemaStudioViewModel,
    tasks: List<ProductionTaskEntity>
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("MODULE 6 & 10: PERSISTENT DAG QUEUE & ERROR RECOVERY", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
        if (tasks.isEmpty()) {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No persistent production tasks queued yet.", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Start One-Click Movie Production to create the 21-stage dependency graph in Room DB.", color = TextSecondary, fontSize = 10.sp)
                }
            }
        } else {
            tasks.forEach { task ->
                val color = when (task.status) {
                    ProductionTaskStatus.COMPLETED.name -> NeonEmerald
                    ProductionTaskStatus.FAILED.name -> CrimsonRed
                    ProductionTaskStatus.WAITING_APPROVAL.name -> CinemaGold
                    ProductionTaskStatus.RUNNING.name -> CyberCyan
                    ProductionTaskStatus.PAUSED.name -> AdyaNeonOrange
                    else -> TextMuted
                }
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("p10_dag_task_${task.stageOrder}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${task.stageOrder}. ${task.title}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(task.status, color = color, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                        Text(
                            "Provider: ${task.providerId ?: "local"} • Retries: ${task.retryCount}/${task.maxRetries} • Deps: ${task.dependsOnTaskIds.ifBlank { "Root" }}",
                            color = TextSecondary,
                            fontSize = 9.sp
                        )
                        task.outputSummary?.let {
                            Text(it, color = TextSecondary, fontSize = 10.sp)
                        }
                        task.errorMessage?.let {
                            Text("Error: $it", color = CrimsonRed, fontSize = 10.sp)
                        }

                        if (task.status == ProductionTaskStatus.WAITING_APPROVAL.name) {
                            Button(
                                onClick = { viewModel.approveTaskCheckpoint(task.taskId) },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("p10_approve_checkpoint_${task.stageOrder}")
                            ) {
                                Text("Approve Checkpoint & Continue", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        } else if (task.status == ProductionTaskStatus.FAILED.name) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.retryPhase10Task(task.taskId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AdyaNeonOrange),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("p10_retry_task_${task.stageOrder}")
                                ) {
                                    Text("Retry (${task.retryCount}/${task.maxRetries})", fontSize = 11.sp)
                                }
                                if (task.taskType == ProductionTaskType.VIDEO_GENERATION.name) {
                                    OutlinedButton(
                                        onClick = { viewModel.approveProviderSwitch(task.providerId ?: "google-veo", "standalone-seedance-original") },
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("p10_approve_provider_switch_btn")
                                    ) {
                                        Text("Approve Switch -> Local", fontSize = 10.sp)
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
fun ScriptDoctorAndQcTab(
    viewModel: CinemaStudioViewModel,
    qcReport: ComprehensiveQcReport?,
    scriptDoctor: ComprehensiveScriptDoctorReport?,
    isBusy: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Module 8: QC
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("MODULE 8: QUALITY CONTROL ENGINE", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    Button(
                        onClick = { viewModel.runPhase10QualityControl() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("p10_run_qc_btn")
                    ) { Text("Run QC Audit", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                }

                if (qcReport != null) {
                    val qcColor = when (qcReport.overallStatus) {
                        QualityControlStatus.READY -> NeonEmerald
                        QualityControlStatus.WARNING -> CinemaGold
                        QualityControlStatus.BLOCKED -> CrimsonRed
                    }
                    Surface(
                        color = qcColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, qcColor),
                        modifier = Modifier.fillMaxWidth().testTag("p10_qc_status_banner")
                    ) {
                        Text(
                            text = "QC: ${qcReport.overallStatus.name} (${qcReport.readinessPercent}%) • Playable MP4 Export: ${if (qcReport.canExportPlayableMp4) "ALLOWED" else "BLOCKED"}",
                            color = qcColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    qcReport.findings.forEach { finding ->
                        Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("[${finding.severity.name} • ${finding.category}]", color = if (finding.severity == QualityControlStatus.BLOCKED) CrimsonRed else CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(finding.description, color = TextPrimary, fontSize = 10.sp)
                                Text("Fix: ${finding.recommendedFix}", color = CyberCyan, fontSize = 9.sp)
                            }
                        }
                    }
                    qcReport.passedChecks.forEach { p ->
                        Text("✓ $p", color = NeonEmerald, fontSize = 10.sp)
                    }
                }
            }
        }

        // Module 9: AI Script Doctor
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("MODULE 9: AI SCRIPT DOCTOR", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    Button(
                        onClick = { viewModel.runPhase10ScriptDoctor() },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("p10_run_script_doctor_btn")
                    ) { Text("Review Script", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                }

                if (scriptDoctor != null) {
                    Text("Source: ${scriptDoctor.analysisSource}", color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("• Structure: ${scriptDoctor.structureNotes}", color = TextPrimary, fontSize = 10.sp)
                    Text("• Character Dev: ${scriptDoctor.characterDevelopmentNotes}", color = TextPrimary, fontSize = 10.sp)
                    Text("• Dialogue: ${scriptDoctor.dialogueQualityNotes}", color = TextPrimary, fontSize = 10.sp)
                    Text("• Pacing: ${scriptDoctor.scenePacingNotes}", color = TextPrimary, fontSize = 10.sp)
                    Text("• Emotion: ${scriptDoctor.emotionalProgressionNotes}", color = TextPrimary, fontSize = 10.sp)
                    Text("• Action Continuity: ${scriptDoctor.actionContinuityNotes}", color = TextPrimary, fontSize = 10.sp)
                    Text("• Climax: ${scriptDoctor.climaxAssessment}", color = TextPrimary, fontSize = 10.sp)
                    Text("• Ending: ${scriptDoctor.endingAssessment}", color = TextPrimary, fontSize = 10.sp)

                    if (scriptDoctor.plotHoleAlerts.isNotEmpty()) {
                        Text("Plot Hole Alerts:", color = AdyaNeonOrange, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        scriptDoctor.plotHoleAlerts.forEach { alert ->
                            Text("⚠ $alert", color = AdyaNeonOrange, fontSize = 10.sp)
                        }
                    }

                    scriptDoctor.suggestions.forEach { sug ->
                        Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${sug.dimension} ${sug.targetSceneNumber?.let { "(Scene #$it)" } ?: "(Master Story)"}", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(sug.issueSummary, color = TextPrimary, fontSize = 10.sp)
                                Text("Proposal: ${sug.proposedRevision}", color = TextSecondary, fontSize = 10.sp)
                                OutlinedButton(
                                    onClick = { viewModel.applyScriptDoctorSuggestion(sug.suggestionId) },
                                    enabled = !sug.isApplied,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(if (sug.isApplied) "Applied (Respecting Locks)" else "Apply Revision (Requires Unlock)", fontSize = 10.sp)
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
fun FinalReportTab(
    viewModel: CinemaStudioViewModel,
    report: FinalMovieProductionReport?,
    isBusy: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("MODULE 14: FINAL PRODUCTION REPORT", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
            Button(
                onClick = { viewModel.generatePhase10FinalReport() },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("p10_generate_final_report_btn")
            ) { Text("Generate Report", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        }

        if (report == null) {
            Surface(color = StudioSurface, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Tap 'Generate Report' to compile all 10 production audit sections from Room DB and export artifacts.",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            val sections = listOf(
                "1. Production Summary" to report.productionSummary,
                "2. Scene Completion Report" to report.sceneCompletionReport,
                "3. Asset Report" to report.assetReport,
                "4. Character Consistency Report" to report.characterConsistencyReport,
                "5. Audio Report" to report.audioReport,
                "6. Video Report" to report.videoReport,
                "7. Failed Task Report" to report.failedTaskReport,
                "8. Cost Report" to report.costReport,
                "9. Rendering Report" to report.renderingReport,
                "10. Final Export Information" to report.finalExportInfo
            )
            sections.forEach { (heading, body) ->
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(heading, color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(body, color = TextPrimary, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
