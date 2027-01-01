package com.example.ui.screens

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.GeminiFilmPrepEngine
import com.example.ai.GeminiSixEnginePrepState
import com.example.ai.PrepStepStatus
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

/**
 * 1. AI STORY INTELLIGENCE ENGINE SCREEN
 *
 * Inputs: Movie title, Genre, Language, Duration, Story concept, Target audience, Visual style.
 * Outputs: Movie logline, Synopsis, Complete story, Beginning, Middle, Climax, Ending.
 * Allows drafting, saving, and routing into Screenplay Engine.
 */
@Composable
fun StoryGeneratorScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val currentStory by viewModel.currentStory.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isStoryGenerating.collectAsStateWithLifecycle()
    val generationError by viewModel.storyGenerationError.collectAsStateWithLifecycle()
    val generationStatus by viewModel.storyGenerationStatus.collectAsStateWithLifecycle()
    val isGeminiToolBusy by viewModel.isGeminiToolBusy.collectAsStateWithLifecycle()
    val geminiToolError by viewModel.geminiToolError.collectAsStateWithLifecycle()
    val geminiToolStatus by viewModel.geminiToolStatus.collectAsStateWithLifecycle()
    val sceneBreakdowns by viewModel.lastSceneBreakdowns.collectAsStateWithLifecycle()
    val mediaPromptBundle by viewModel.lastMediaPromptBundle.collectAsStateWithLifecycle()
    val aiProductionPlan by viewModel.lastAiProductionPlan.collectAsStateWithLifecycle()
    val sixEnginePrepState by viewModel.geminiSixEnginePrepState.collectAsStateWithLifecycle()
    val isStoryApproved by viewModel.isCurrentStoryApproved.collectAsStateWithLifecycle()
    val isPhase22Busy by viewModel.isPhase22Busy.collectAsStateWithLifecycle()
    val phase22Feedback by viewModel.phase22Feedback.collectAsStateWithLifecycle()
    val phase22Error by viewModel.phase22Error.collectAsStateWithLifecycle()
    val activeProjectId by viewModel.currentProjectId.collectAsStateWithLifecycle()
    val movieProjects by viewModel.movieProjects.collectAsStateWithLifecycle()

    val currentProject = remember(movieProjects, activeProjectId) {
        movieProjects.find { it.id == activeProjectId }
    }

    var title by remember(activeProjectId) { mutableStateOf(currentProject?.title ?: "MAYAAVI: THE ULTRA CINEMA") }
    var genre by remember(activeProjectId) { mutableStateOf(currentProject?.genre ?: "Science Fiction") }
    var language by remember(activeProjectId) { mutableStateOf(currentProject?.language ?: "Hindi") }
    var durationMinutes by remember(activeProjectId) { mutableIntStateOf(currentProject?.durationMinutes ?: 135) }
    var storyConcept by remember(activeProjectId) {
        mutableStateOf(
            currentProject?.synopsis?.takeIf { it.isNotBlank() }
                ?: "In 2049 Neo-Kashi, an anomalous memory architect uncovers an encrypted neural timeline that reveals humanity's upcoming extinction event, forcing him into a cat-and-mouse hunt against the shadow syndicates."
        )
    }
    var targetAudience by remember { mutableStateOf("Pan-India Action & Global Sci-Fi") }
    var visualStyle by remember(activeProjectId) { mutableStateOf(currentProject?.visualStyle ?: "Hollywood Nolan IMAX 70mm") }
    var directorNotes by remember { mutableStateOf("Deepen character conflict, emotional stakes, and visual scale.") }

    var selectedTab by remember { mutableIntStateOf(0) }
    val clipboardManager = LocalClipboardManager.current
    var copiedNotice by remember { mutableStateOf(false) }

    val genreOptions = listOf("Science Fiction", "Mythological Cyber", "Action Thriller", "Cyberpunk Neo-Noir", "Psychological Drama", "Period War Epic")
    val languageOptions = listOf("Hindi", "English", "Odia", "Hinglish", "Pan-India Multi-Lang")
    val audienceOptions = listOf("Pan-India Action & Global Sci-Fi", "Gen-Z Cinephiles", "Family & Universal", "Mature Dark Noir")
    val visualStyleOptions = listOf("Hollywood Nolan IMAX 70mm", "Blade Runner 2049 Deakins", "Dune Arri Alexa 65", "Wes Anderson Symmetrical")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("story_generator_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Banner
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(CinemaGold)
                                )
                                Text(
                                    text = "ENGINE 02: AI STORY INTELLIGENCE",
                                    color = CinemaGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }

                            Surface(
                                color = CinemaGold.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "GEMINI 4 HYDROGEN",
                                    color = CinemaGold,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "Cinematic Story Architecture Generator",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Powered by Firebase AI Logic + App Check (no API key in APK). Automatic fallback: gemini-3.5-flash-lite. Generated stories save automatically in Room DB (v40).",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Input Parameters Form Card
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "STORY CONFIGURATION PARAMETERS",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )

                        // Movie Title
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Movie Title", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("story_title_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CinemaGold,
                                unfocusedBorderColor = StudioCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        // Genre Selection
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Genre", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                genreOptions.forEach { g ->
                                    val isSel = g == genre
                                    Surface(
                                        color = if (isSel) CinemaGold else StudioSurfaceVariant,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { genre = g }
                                    ) {
                                        Text(
                                            text = g,
                                            color = if (isSel) StudioBackground else TextPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Language & Duration Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Language", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    languageOptions.forEach { lang ->
                                        val isSel = lang == language
                                        Surface(
                                            color = if (isSel) CinemaGold else StudioSurfaceVariant,
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { language = lang }
                                        ) {
                                            Text(
                                                text = lang,
                                                color = if (isSel) StudioBackground else TextPrimary,
                                                fontSize = 9.sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Column(modifier = Modifier.width(100.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Duration: ${durationMinutes}m", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(90, 120, 150).forEach { dur ->
                                        val isSel = dur == durationMinutes
                                        Surface(
                                            color = if (isSel) CinemaGold else StudioSurfaceVariant,
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { durationMinutes = dur }
                                        ) {
                                            Text(
                                                text = "${dur}m",
                                                color = if (isSel) StudioBackground else TextPrimary,
                                                fontSize = 9.sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Story Concept / Premise + Hindi Sample & Original Concept Brainstormer
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Story Concept ($language)", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                            OutlinedButton(
                                onClick = {
                                    title = "अंतिम किरण (Antim Kiran)"
                                    genre = "Science Fiction"
                                    language = "Hindi"
                                    durationMinutes = 120
                                    storyConcept = "साल 2048 में वाराणसी के एक युवा वैज्ञानिक को एक रहस्यमयी संदेश मिलता है जो भविष्य की समय-रेखा को बचाने की आखिरी उम्मीद है।"
                                },
                                enabled = !isGenerating && !sixEnginePrepState.isRunning,
                                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("fill_hindi_concept_button")
                            ) {
                                Icon(Icons.Default.Translate, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Hindi Sample Input", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.brainstormOriginalMovieConcept(
                                        genre = genre,
                                        language = language,
                                        visualStyle = visualStyle,
                                        seedPrompt = storyConcept
                                    ) { concept ->
                                        title = concept.title
                                        storyConcept = "${concept.logline}\n\n${concept.premise}"
                                    }
                                },
                                enabled = !isPhase22Busy && !isGenerating && !sixEnginePrepState.isRunning,
                                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("brainstorm_concept_button")
                            ) {
                                if (isPhase22Busy) {
                                    CircularProgressIndicator(color = CinemaGold, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Brainstorming...", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Default.Lightbulb, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Brainstorm Concept", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            }
                        }

                        OutlinedTextField(
                            value = storyConcept,
                            onValueChange = { storyConcept = it },
                            label = { Text("Story Concept & Premise", fontSize = 11.sp) },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth().testTag("story_concept_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CinemaGold,
                                unfocusedBorderColor = StudioCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        phase22Feedback?.let { msg ->
                            Text(msg, color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                        phase22Error?.let { err ->
                            Text(err, color = KineRed, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }

                        // Target Audience & Visual Style
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Target Audience", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                audienceOptions.forEach { aud ->
                                    val isSel = aud == targetAudience
                                    Surface(
                                        color = if (isSel) CyberCyan.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                        shape = RoundedCornerShape(6.dp),
                                        border = if (isSel) BorderStroke(1.dp, CyberCyan) else null,
                                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { targetAudience = aud }
                                    ) {
                                        Text(
                                            text = aud,
                                            color = if (isSel) CyberCyan else TextPrimary,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Visual Style", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                visualStyleOptions.forEach { vs ->
                                    val isSel = vs == visualStyle
                                    Surface(
                                        color = if (isSel) NeonAmber.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                        shape = RoundedCornerShape(6.dp),
                                        border = if (isSel) BorderStroke(1.dp, NeonAmber) else null,
                                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { visualStyle = vs }
                                    ) {
                                        Text(
                                            text = vs,
                                            color = if (isSel) NeonAmber else TextPrimary,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Generate Button
                        Button(
                            onClick = {
                                viewModel.generateStory(
                                    movieTitle = title,
                                    genre = genre,
                                    language = language,
                                    durationMinutes = durationMinutes,
                                    storyConcept = storyConcept,
                                    targetAudience = targetAudience,
                                    visualStyle = visualStyle
                                )
                            },
                            enabled = !isGenerating && !sixEnginePrepState.isRunning && storyConcept.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("generate_story_button")
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(color = StudioBackground, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generating via Firebase AI Logic...", color = StudioBackground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("GENERATE CINEMATIC STORY", color = StudioBackground, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            }
                        }

                        // 6-Engine Gemini Auto-Prepare Film Button (Story -> Characters -> World -> Screenplay -> Dialogue -> AI Director)
                        OutlinedButton(
                            onClick = {
                                viewModel.autoPrepareFilmFromStory(
                                    movieTitle = title,
                                    genre = genre,
                                    language = language,
                                    durationMinutes = durationMinutes,
                                    storyConcept = storyConcept,
                                    targetAudience = targetAudience,
                                    visualStyle = visualStyle
                                )
                            },
                            enabled = !isGenerating && !sixEnginePrepState.isRunning && storyConcept.isNotBlank(),
                            border = BorderStroke(1.2.dp, NeonCyan),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = NeonCyan.copy(alpha = 0.14f),
                                contentColor = NeonCyan
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("auto_prepare_film_6_engines_button")
                        ) {
                            if (sixEnginePrepState.isRunning) {
                                CircularProgressIndicator(color = NeonCyan, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "PREPARING: ${sixEnginePrepState.activeEngine?.displayName ?: "GEMINI"} (${sixEnginePrepState.completedCount}/6)",
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            } else {
                                Icon(Icons.Default.MovieFilter, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "AUTO-PREPARE FILM WITH GEMINI (ALL 6 ENGINES)",
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        // Saved Status Banner if succeeded
                        generationStatus?.let { statusMsg ->
                            Surface(
                                color = NeonEmerald.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("story_saved_status_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = statusMsg,
                                        color = TextPrimary,
                                        fontSize = 10.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Error Banner if failed
                        generationError?.let { err ->
                            Surface(
                                color = KineRed.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, KineRed.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("story_generation_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = KineRed, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = err,
                                        color = TextPrimary,
                                        fontSize = 10.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            viewModel.generateStory(
                                                movieTitle = title,
                                                genre = genre,
                                                language = language,
                                                durationMinutes = durationMinutes,
                                                storyConcept = storyConcept,
                                                targetAudience = targetAudience,
                                                visualStyle = visualStyle
                                            )
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("retry_generate_story_button")
                                    ) {
                                        Text("Retry", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live 6-Engine Gemini Film Preparation Pipeline Card
            item {
                GeminiSixEnginePipelineCard(
                    state = sixEnginePrepState,
                    onOpenScreenplay = { viewModel.navigateTo(AppScreen.SCREENPLAY_EDITOR) },
                    onOpenCharacters = { viewModel.navigateTo(AppScreen.CHARACTER_DNA_STUDIO) },
                    onOpenWorldBuilding = { viewModel.selectEngine(7) },
                    onOpenDialogue = { viewModel.navigateTo(AppScreen.DIALOGUE_STUDIO) },
                    onOpenDirector = { viewModel.navigateTo(AppScreen.AI_DIRECTOR_CONSOLE) }
                )
            }

            // Output Sections Tabs & Cards
            val activeStoryEntity = currentStory
            if (activeStoryEntity != null) {
                item {
                    val tabs = listOf("Story Arc", "Beginning", "Middle", "Climax", "Ending", "Synopsis", "Logline")

                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StudioCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val savedTimestampLabel = remember(activeStoryEntity.updatedAt) {
                                    java.text.SimpleDateFormat("dd MMM HH:mm:ss", java.util.Locale.getDefault())
                                        .format(java.util.Date(activeStoryEntity.updatedAt))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "GENERATED STORY ARCHITECTURE",
                                        color = CinemaGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                    Text(
                                        text = activeStoryEntity.movieTitle,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = "SAVED IN ROOM DB v40 • ${activeStoryEntity.language} • $savedTimestampLabel",
                                        color = NeonEmerald,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("story_room_saved_badge")
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(
                                                AnnotatedString(
                                                    "TITLE: ${activeStoryEntity.movieTitle}\nLOGLINE: ${activeStoryEntity.logline}\n\nSYNOPSIS:\n${activeStoryEntity.synopsis}\n\nSTORY:\n${activeStoryEntity.completeStory}"
                                                )
                                            )
                                            copiedNotice = true
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("copy_story_button")
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = CinemaGold, modifier = Modifier.size(18.dp))
                                    }

                                    Button(
                                        onClick = { viewModel.navigateTo(AppScreen.SCREENPLAY_EDITOR) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold.copy(alpha = 0.2f)),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text("To Screenplay →", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Phase 22 Story Approval Gate for Screenplay Conversion
                            Surface(
                                color = if (isStoryApproved) NeonEmerald.copy(alpha = 0.14f) else CinemaGold.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isStoryApproved) NeonEmerald else CinemaGold.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isStoryApproved) "STORY APPROVED FOR SCREENPLAY" else "APPROVAL REQUIRED FOR SCREENPLAY",
                                            color = if (isStoryApproved) NeonEmerald else CinemaGold,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = if (isStoryApproved) {
                                                "Ready to convert into continuous scenes in Screenplay Engine."
                                            } else {
                                                "Approve this saved story to unlock scene-by-scene Screenplay conversion."
                                            },
                                            color = TextSecondary,
                                            fontSize = 9.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { viewModel.approveCurrentStoryForScreenplay(!isStoryApproved) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isStoryApproved) StudioSurfaceVariant else NeonEmerald
                                        ),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("approve_story_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isStoryApproved) Icons.Default.CheckCircle else Icons.Default.Verified,
                                            contentDescription = null,
                                            tint = if (isStoryApproved) NeonEmerald else StudioBackground,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isStoryApproved) "Approved" else "Approve Story",
                                            color = if (isStoryApproved) NeonEmerald else StudioBackground,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Tabs Navigation
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                tabs.forEachIndexed { index, tabTitle ->
                                    val isSel = index == selectedTab
                                    Surface(
                                        color = if (isSel) CinemaGold else StudioSurfaceVariant,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { selectedTab = index }
                                    ) {
                                        Text(
                                            text = tabTitle,
                                            color = if (isSel) StudioBackground else TextPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            // Selected Content Display
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val contentText = when (selectedTab) {
                                    0 -> activeStoryEntity.completeStory
                                    1 -> activeStoryEntity.beginning
                                    2 -> activeStoryEntity.middle
                                    3 -> activeStoryEntity.climax
                                    4 -> activeStoryEntity.ending
                                    5 -> activeStoryEntity.synopsis
                                    else -> activeStoryEntity.logline
                                }

                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = tabs[selectedTab].uppercase(),
                                            color = CinemaGold,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${contentText.split(" ").size} words",
                                            color = TextSecondary,
                                            fontSize = 8.sp
                                        )
                                    }
                                    Text(
                                        text = contentText,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Gemini 4 Hydrogen Live Production Intelligence Suite
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("gemini_live_tools_card")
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
                                text = "GEMINI 4 HYDROGEN PRODUCTION INTELLIGENCE SUITE",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            if (isGeminiToolBusy) {
                                CircularProgressIndicator(
                                    color = CinemaGold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = directorNotes,
                            onValueChange = { directorNotes = it },
                            label = { Text("Director Polish & Prompt Focus Notes", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = StudioCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.improveCurrentStory(directorNotes) },
                                enabled = !isGeminiToolBusy && activeStoryEntity != null,
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold.copy(alpha = 0.2f)),
                                border = BorderStroke(1.dp, CinemaGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("improve_story_button")
                            ) {
                                Text("AI Improve Story", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { viewModel.generateSceneBreakdownFromStory(5) },
                                enabled = !isGeminiToolBusy && activeStoryEntity != null,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.16f)),
                                border = BorderStroke(1.dp, NeonCyan),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("scene_breakdown_button")
                            ) {
                                Text("Scene Breakdown", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.generateMediaPromptsForScene(
                                        sceneTitle = title,
                                        sceneAction = storyConcept,
                                        visualStyle = visualStyle
                                    )
                                },
                                enabled = !isGeminiToolBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                                border = BorderStroke(1.dp, StudioCardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("media_prompts_button")
                            ) {
                                Text("Image/Video Prompts", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { viewModel.generateAiProductionPlan() },
                                enabled = !isGeminiToolBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_production_plan_button")
                            ) {
                                Text("AI Production Plan", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (!geminiToolStatus.isNullOrBlank()) {
                            Text(geminiToolStatus.orEmpty(), color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (!geminiToolError.isNullOrBlank()) {
                            Text(geminiToolError.orEmpty(), color = KineRed, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }

                        if (sceneBreakdowns.isNotEmpty()) {
                            Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("SCENE BREAKDOWN (${sceneBreakdowns.size})", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    sceneBreakdowns.forEach { sb ->
                                        Text(
                                            text = "S${sb.sceneNumber}: ${sb.slugline} (${sb.estimatedDurationSec}s • ${sb.mood})\n${sb.summary}",
                                            color = TextPrimary,
                                            fontSize = 10.sp,
                                            lineHeight = 14.sp
                                        )
                                    }
                                }
                            }
                        }

                        mediaPromptBundle?.let { bundle ->
                            Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("ENGINEERED IMAGE & VIDEO PROMPTS", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text("Image Prompt: ${bundle.imagePrompt}", color = TextPrimary, fontSize = 10.sp)
                                    Text("Video Motion: ${bundle.videoMotionPrompt}", color = TextSecondary, fontSize = 10.sp)
                                    Text("Camera Vector: ${bundle.cameraVectorPrompt}", color = TextMuted, fontSize = 9.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { viewModel.navigateTo(AppScreen.IMAGE_STUDIO) }) {
                                            Text("Open Image Studio", color = CinemaGold, fontSize = 10.sp)
                                        }
                                        TextButton(onClick = { viewModel.navigateTo(AppScreen.VIDEO_STUDIO) }) {
                                            Text("Open Video Studio", color = NeonCyan, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }

                        aiProductionPlan?.let { plan ->
                            Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("EXECUTIVE AI PRODUCTION PLAN", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(plan.executiveOverview, color = TextPrimary, fontSize = 10.sp)
                                    plan.recommendedProviders.forEach { (cat, prov) ->
                                        Text("• $cat -> $prov", color = TextSecondary, fontSize = 10.sp)
                                    }
                                    plan.riskAndContinuityNotes.forEach { note ->
                                        Text("! $note", color = CinemaGold, fontSize = 9.sp)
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
private fun GeminiSixEnginePipelineCard(
    state: GeminiSixEnginePrepState,
    onOpenScreenplay: () -> Unit,
    onOpenCharacters: () -> Unit,
    onOpenWorldBuilding: () -> Unit,
    onOpenDialogue: () -> Unit,
    onOpenDirector: () -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gemini_six_engine_pipeline_card")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GEMINI 6-ENGINE FILM PREPARATION PIPELINE",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "Write only your story — Firebase AI Logic prepares Story, Characters, World, Screenplay, Dialogue & Director Plan.",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }
                Surface(
                    color = if (state.isAllSixCompleted) NeonEmerald.copy(alpha = 0.18f) else StudioSurfaceVariant,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "${state.completedCount}/6 READY",
                        color = if (state.isAllSixCompleted) NeonEmerald else CinemaGold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (state.isRunning || state.progress > 0f) {
                LinearProgressIndicator(
                    progress = { state.progress.coerceIn(0f, 1f) },
                    color = if (state.isAllSixCompleted) NeonEmerald else NeonCyan,
                    trackColor = StudioSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.steps.forEach { step ->
                    val badgeColor = when (step.status) {
                        PrepStepStatus.COMPLETED -> NeonEmerald
                        PrepStepStatus.RUNNING -> NeonCyan
                        PrepStepStatus.FAILED -> KineRed
                        PrepStepStatus.API_NOT_CONFIGURED -> NeonAmber
                        PrepStepStatus.PENDING -> TextMuted
                    }
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "E0${step.engine.engineNumber} • ${step.engine.displayName}",
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = step.detail,
                                    color = TextSecondary,
                                    fontSize = 9.sp,
                                    lineHeight = 13.sp
                                )
                            }
                            Text(
                                text = step.status.label,
                                color = badgeColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            state.errorMessage?.let { err ->
                Surface(
                    color = KineRed.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, KineRed.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        color = TextPrimary,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            state.summaryMessage?.let { msg ->
                Surface(
                    color = NeonEmerald.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = msg,
                            color = TextPrimary,
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                        state.featuredDialogue?.let { dlg ->
                            Text(
                                text = "Dialogue (${dlg.characterName}): ${dlg.dialogueHindiDevanagari.ifBlank { dlg.dialogueEnglishSub }}",
                                color = CinemaGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        state.directorBlueprint?.let { bp ->
                            Text(
                                text = "Director Vision: ${bp.directorialVision}",
                                color = NeonCyan,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AssistChip(onClick = onOpenCharacters, label = { Text("Characters (${state.characters.size})", fontSize = 10.sp) })
                            AssistChip(onClick = onOpenWorldBuilding, label = { Text("World Bible", fontSize = 10.sp) })
                            AssistChip(onClick = onOpenScreenplay, label = { Text("Screenplay (${state.scenes.size})", fontSize = 10.sp) })
                            AssistChip(onClick = onOpenDialogue, label = { Text("Dialogue", fontSize = 10.sp) })
                            AssistChip(onClick = onOpenDirector, label = { Text("AI Director", fontSize = 10.sp) })
                        }
                    }
                }
            }
        }
    }
}
