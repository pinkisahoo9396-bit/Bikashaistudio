package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.OneClickProductionPipeline
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

val MOVIE_GENRES = listOf(
    "Science Fiction",
    "Action",
    "Adventure",
    "Fantasy",
    "Horror",
    "Thriller",
    "Romance",
    "Comedy",
    "Historical",
    "Mythological"
)

val MOVIE_LANGUAGES = listOf(
    "Hindi",
    "English",
    "Odia",
    "Hindi + Multi-Lang Dub",
    "Tamil",
    "Telugu",
    "Bengali"
)

val MOVIE_QUALITIES = listOf(
    "4K UHD Master (60fps)",
    "1080p Cinema Master",
    "720p Quick Cut"
)

val PIPELINE_STEPS = listOf(
    "STEP 01: Generate complete narrative story",
    "STEP 02: Generate industry screenplay & scenes",
    "STEP 03: Generate character DNA profiles",
    "STEP 04: Generate character reference images",
    "STEP 05: Create character consistency profiles",
    "STEP 06: Generate world & location references",
    "STEP 07: Generate scene-by-scene storyboard",
    "STEP 08: Generate cinematic shot lists",
    "STEP 09: Generate 8K AI keyframe images",
    "STEP 10: Generate AI video clips (Veo / Seedance)",
    "STEP 11: Generate character dialogue & voice clones",
    "STEP 12: Generate frame-accurate lip synchronization",
    "STEP 13: Compose 4-stem adaptive background music",
    "STEP 14: Synthesize foley & cinematic sound effects",
    "STEP 15: Assemble scenes into multi-track timeline",
    "STEP 16: Render & package final 4K cinema movie"
)

@Composable
fun OneClickMovieStudioScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val pipeline by viewModel.oneClickPipeline.collectAsState()

    var title by remember { mutableStateOf(pipeline.movieTitle) }
    var selectedGenre by remember { mutableStateOf(pipeline.genre) }
    var selectedLanguage by remember { mutableStateOf(pipeline.language) }
    var durationMinutes by remember { mutableIntStateOf(pipeline.durationMinutes) }
    var storyIdea by remember { mutableStateOf(pipeline.storyIdea) }
    var selectedQuality by remember { mutableStateOf(pipeline.videoQuality) }

    var isAutomating by remember { mutableStateOf(false) }
    var inspectingStepIndex by remember { mutableIntStateOf(1) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("one_click_movie_studio_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Phase 25 Supreme One-Click Full Movie Production Orchestrator Entry
            item {
                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PHASE 25 • 20-ENGINE ORCHESTRATOR",
                                color = NeonGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Resumable 20-step workflow, AI Director, Scene Matrix & Cost Control",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { viewModel.navigateTo(AppScreen.PHASE25_MOVIE_ORCHESTRATOR) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("open_phase25_orchestrator_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonGold,
                                contentColor = ObsidianCore
                            )
                        ) {
                            Text("Open P25", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Phases 26–28 Global AI Technology Partnership Center & Autonomous Agent Entry
            item {
                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PHASES 26–28 • GLOBAL AI PARTNERSHIP CENTER",
                                color = CyberCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "10% Revenue-Share Proposals, Draft PDFs, Autonomous Agent & Architecture Audit",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { viewModel.navigateTo(AppScreen.GLOBAL_PARTNERSHIP_CENTER) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("open_global_partnership_center_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = ObsidianCore
                            )
                        ) {
                            Text("Partners", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Header
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Surface(
                                    color = CinemaGold.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "16-STEP AUTONOMOUS PIPELINE",
                                        color = CinemaGold,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "ONE-CLICK AI MOVIE CREATION",
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { viewModel.navigateTo(AppScreen.PRODUCTION_MANAGER) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold.copy(alpha = 0.2f)),
                                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text("20 Engines", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text("Dashboard", color = TextPrimary, fontSize = 10.sp)
                                }
                            }
                        }

                        Text(
                            text = "Transform your initial story idea into a complete cinematic movie through an integrated, reviewable, automated 16-step production pipeline.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Production Parameters Inputs Card
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "MOVIE PRODUCTION PARAMETERS",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )

                        // Movie Title Input
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Movie Title", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("movie_title_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CinemaGold,
                                unfocusedBorderColor = StudioCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        // Genre Selector
                        Text("Movie Genre:", color = TextSecondary, fontSize = 9.sp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MOVIE_GENRES.forEach { genre ->
                                val isSelected = genre == selectedGenre
                                Surface(
                                    color = if (isSelected) CinemaGold else StudioSurfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedGenre = genre }
                                ) {
                                    Text(
                                        text = genre,
                                        color = if (isSelected) StudioBackground else TextPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Language Selector
                        Text("Movie Language:", color = TextSecondary, fontSize = 9.sp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MOVIE_LANGUAGES.forEach { lang ->
                                val isSelected = lang == selectedLanguage
                                Surface(
                                    color = if (isSelected) NeonCyan else StudioSurfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedLanguage = lang }
                                ) {
                                    Text(
                                        text = lang,
                                        color = if (isSelected) StudioBackground else TextPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Duration Preset Chips & Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Movie Duration:", color = TextSecondary, fontSize = 10.sp)
                            Text(
                                if (durationMinutes == 60) "60 Min (1-Hour Full Movie • Free)" else "${durationMinutes} Minutes (Feature Film)",
                                color = CinemaGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Quick Presets: 15m Short, 60m 1-Hour Full Movie, 120m Blockbuster, 180m Epic
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(15 to "15m Short", 30 to "30m Mid", 60 to "1-Hour Full Movie (Free)", 120 to "2-Hour Film").forEach { (mins, label) ->
                                val isSelected = durationMinutes == mins
                                Surface(
                                    color = if (isSelected) CinemaGold else StudioSurfaceVariant,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { durationMinutes = mins }
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) StudioBackground else TextPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Slider(
                            value = durationMinutes.toFloat(),
                            onValueChange = { durationMinutes = it.toInt() },
                            valueRange = 10f..180f,
                            steps = 10,
                            colors = SliderDefaults.colors(
                                thumbColor = CinemaGold,
                                activeTrackColor = CinemaGold,
                                inactiveTrackColor = StudioSurfaceVariant
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("duration_slider")
                        )

                        // Story Idea Multiline
                        OutlinedTextField(
                            value = storyIdea,
                            onValueChange = { storyIdea = it },
                            label = { Text("Story Idea / Core Premise", fontSize = 10.sp) },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth().testTag("story_idea_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CinemaGold,
                                unfocusedBorderColor = StudioCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        // Video Quality
                        Text("Target Video Quality:", color = TextSecondary, fontSize = 9.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MOVIE_QUALITIES.forEach { quality ->
                                val isSelected = quality == selectedQuality
                                Surface(
                                    color = if (isSelected) NeonEmerald.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (isSelected) NeonEmerald else Color.Transparent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedQuality = quality }
                                ) {
                                    Text(
                                        text = quality,
                                        color = if (isSelected) NeonEmerald else TextSecondary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }

                        // Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    isAutomating = true
                                    viewModel.updateOneClickParams(
                                        title = title,
                                        genre = selectedGenre,
                                        language = selectedLanguage,
                                        duration = durationMinutes,
                                        idea = storyIdea,
                                        style = "Hollywood Nolan IMAX 70mm",
                                        quality = selectedQuality
                                    )
                                    viewModel.createMovieProject(
                                        title = title,
                                        genre = selectedGenre,
                                        language = selectedLanguage,
                                        durationMinutes = durationMinutes,
                                        visualStyle = "Hollywood Nolan IMAX 70mm",
                                        videoQuality = selectedQuality,
                                        synopsis = storyIdea
                                    )
                                    isAutomating = false
                                    viewModel.navigateTo(AppScreen.PHASE25_MOVIE_ORCHESTRATOR)
                                },
                                enabled = !isAutomating && title.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("start_one_click_production_btn")
                            ) {
                                Icon(Icons.Default.AutoAwesomeMotion, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isAutomating) "Saving..." else "Launch Real 20-Engine P25",
                                    color = StudioBackground,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    viewModel.updateOneClickParams(
                                        title = title,
                                        genre = selectedGenre,
                                        language = selectedLanguage,
                                        duration = durationMinutes,
                                        idea = storyIdea,
                                        style = "Hollywood Nolan IMAX 70mm",
                                        quality = selectedQuality
                                    )
                                    viewModel.navigateTo(AppScreen.SUPREME_AI_CEO)
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, StudioCardBorder),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("open_ai_ceo_factory_btn")
                            ) {
                                Text("AI CEO Factory", color = TextPrimary, fontSize = 11.sp)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.formulatePhase10Plan(
                                    movieTitle = title.ifBlank { "Untitled Film" },
                                    storyConcept = storyIdea.ifBlank { "Epic cinema production." },
                                    genre = selectedGenre,
                                    language = selectedLanguage,
                                    targetDurationMinutes = durationMinutes,
                                    visualStyle = "Hollywood Nolan IMAX 70mm",
                                    outputQuality = selectedQuality
                                )
                                viewModel.navigateTo(AppScreen.PRODUCTION_CONTROL_CENTER)
                            },
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("open_phase10_control_center_btn")
                        ) {
                            Icon(Icons.Default.PrecisionManufacturing, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Persistent 21-Step DAG & Cost Approval Center", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Interactive Step Inspection & Review Console
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STEP INSPECTION & APPROVAL REVIEW",
                                color = CinemaGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Surface(
                                color = NeonCyan.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "Step #$inspectingStepIndex Review",
                                    color = NeonCyan,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = getStepReviewDetail(inspectingStepIndex, title, selectedGenre, selectedLanguage),
                            color = TextSecondary,
                            fontSize = 10.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(StudioBackground, RoundedCornerShape(6.dp))
                                .padding(10.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.navigateTo(AppScreen.EDITOR)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(36.dp)
                            ) {
                                Icon(Icons.Default.MovieFilter, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Open Cut in Timeline Editor", color = TextPrimary, fontSize = 10.sp)
                            }

                            Button(
                                onClick = {
                                    viewModel.navigateTo(AppScreen.CENSOR)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(36.dp)
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("CBFC Censor Package", color = TextPrimary, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            // 16 Pipeline Steps Status Card
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "16 PRODUCTION PIPELINE STAGES",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )

                            Text(
                                text = "${pipeline.stepsCompleted.size}/16 Approved",
                                color = CinemaGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = pipeline.currentStatusMessage,
                            color = NeonCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        LinearProgressIndicator(
                            progress = { pipeline.stepsCompleted.size / 16f },
                            color = CinemaGold,
                            trackColor = StudioSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PIPELINE_STEPS.forEachIndexed { index, stepName ->
                                val stepNumber = index + 1
                                val isDone = pipeline.stepsCompleted.contains(stepNumber)
                                val isCurrent = pipeline.currentStepIndex == stepNumber
                                val isInspected = inspectingStepIndex == stepNumber

                                Surface(
                                    color = when {
                                        isInspected -> CinemaGold.copy(alpha = 0.2f)
                                        isCurrent -> CinemaGold.copy(alpha = 0.10f)
                                        isDone -> NeonEmerald.copy(alpha = 0.08f)
                                        else -> StudioSurfaceVariant
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isInspected -> CinemaGold
                                            isCurrent -> CinemaGold.copy(alpha = 0.8f)
                                            isDone -> NeonEmerald.copy(alpha = 0.4f)
                                            else -> Color.Transparent
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            inspectingStepIndex = stepNumber
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isDone) Icons.Default.CheckCircle else if (isCurrent) Icons.Default.PlayCircle else Icons.Default.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (isDone) NeonEmerald else if (isCurrent) CinemaGold else TextMuted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = stepName,
                                                color = if (isCurrent || isInspected) CinemaGold else if (isDone) TextPrimary else TextSecondary,
                                                fontSize = 10.sp,
                                                fontWeight = if (isCurrent || isDone || isInspected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }

                                        Surface(
                                            color = StudioCardBackground,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = if (isDone) "APPROVED" else if (isCurrent) "ACTIVE" else "QUEUED",
                                                color = if (isDone) NeonEmerald else if (isCurrent) CinemaGold else TextMuted,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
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
    }
}

private fun getStepReviewDetail(step: Int, title: String, genre: String, lang: String): String {
    return when (step) {
        1 -> "[STAGE 1: STORY ARC]\nTitle: $title | Genre: $genre | Language: $lang\nExecution: Handled by Firebase AI Logic (Gemini) + structured 3-act fallback persisted in Room."
        2 -> "[STAGE 2: SCREENPLAY]\nFormat: Structured INT/EXT scenes & dialogues\nExecution: Stored per scene in Room screenplay table for downstream voice & shot planning."
        3 -> "[STAGE 3: CHARACTER DNA]\nScope: Continuity traits (face, voice, costume, age, personality, expressions, props)\nNote: Pixel-level visual lock requires verified GPU/picked reference images."
        4 -> "[STAGE 4: REFERENCE IMAGES]\nProvider: Tier 2 Free Cloud GPU (FLUX.1-schnell) or Zero-Permission Photo Picker\nRequires configured HTTPS GPU worker (/health verified)."
        5 -> "[STAGE 5: CONSISTENCY ENGINE]\nAudit: Measurable 8-pillar Character & Scene Continuity score (<=75% metadata-only, 100% with verified image binaries)."
        6 -> "[STAGE 6: WORLD REFERENCES]\nLocations, lighting temperature, and camera rules are persisted in Phase 13 / Tier 3.2 continuity ledgers."
        7 -> "[STAGE 7: STORYBOARD PANELS]\nShot specs and framing angles saved to Room StoryboardDao for scene-by-scene production."
        8 -> "[STAGE 8: CINEMATIC SHOT LISTS]\nSequential shot ledger mapped to scenes with verified lens & lighting profiles."
        9 -> "[STAGE 9: KEYFRAME IMAGES]\nRequires Tier 2 Cloud GPU Worker (FLUX.1-schnell). Returns honest OWNER_SETUP_REQUIRED if GPU endpoint is not configured."
        10 -> "[STAGE 10: AI VIDEO CLIPS]\nRequires Tier 2 Cloud GPU Worker (LTX-Video / Wan 2.1). Never simulates or fabricates fake video binaries."
        11 -> "[STAGE 11: DIALOGUE & VOICEOVER]\nLanguage: $lang | Synthesizes real Android TextToSpeech spoken WAV + fallback PCM WAV & synchronized .srt subtitles."
        12 -> "[STAGE 12: LIP-SYNC SYNTHESIS]\nProvider: MuseTalk Cloud GPU (requires >=8GB VRAM worker AND explicit Owner likeness consent)."
        13 -> "[STAGE 13: POLYPHONIC BGM SCORE]\nSynthesizes real 16-bit PCM genre- & language-aware polyphonic RIFF/WAVE music score on-device at ₹0.00."
        14 -> "[STAGE 14: PROCEDURAL FOLEY SFX]\nSynthesizes real 16-bit PCM multi-scene Foley/SFX WAV + 3-track auto-ducked PCM WAV audio mix."
        15 -> "[STAGE 15: TIMELINE & COLOR LUT]\nAssembles ordered edit timeline manifest JSON + Rec.709 Color Grading LUT profile in storage."
        16 -> "[STAGE 16: FINAL MP4 & EXPORT]\nRequires on-device MediaCodec H.264/AAC MP4 render, container validation, ExoPlayer playback & Owner-approved Gallery export."
        else -> "[STAGE $step ARCHITECTURE]\nExecuted via Phase 25 / Tier 3.2 Supreme AI CEO Engine."
    }
}
