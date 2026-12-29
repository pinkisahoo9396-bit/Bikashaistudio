package com.example.ui.screens.mayavinextgen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mayavinextgen.CreativeDomain
import com.example.mayavinextgen.CreativeIdeaBatch
import com.example.mayavinextgen.DecisionMatrixResult
import com.example.mayavinextgen.DecisionOptionInput
import com.example.mayavinextgen.GeminiMayaviIdeaAndDecisionService
import com.example.mayavinextgen.GuardSensitivity
import com.example.mayavinextgen.MayaviAiResult
import com.example.mayavinextgen.MayaviDecisionMatrixEngine
import com.example.mayavinextgen.MayaviHardwareSensorHub
import kotlinx.coroutines.launch

private data class StudioToolLink(val label: String, val routeId: String, val tag: String)

private val TOTAL_STUDIO_TOOLS = listOf(
    StudioToolLink("AI डायरेक्टर", "AI_DIRECTOR_CONSOLE", "mayavi_tool_director"),
    StudioToolLink("सिनेमेटोग्राफी", "CINEMATOGRAPHY", "mayavi_tool_cine"),
    StudioToolLink("स्टोरीबोर्ड", "STORYBOARD", "mayavi_tool_storyboard"),
    StudioToolLink("VFX रूम", "VFX_ROOM", "mayavi_tool_vfx"),
    StudioToolLink("म्यूजिक स्टूडियो", "MUSIC_STUDIO", "mayavi_tool_music"),
    StudioToolLink("JSON स्क्रिप्ट", "SCRIPT_TO_CINEMA", "mayavi_tool_json"),
    StudioToolLink("AI सीरीज़", "SERIAL_TV_NETWORK", "mayavi_tool_series"),
    StudioToolLink("वन-क्लिक मूवी", "PHASE25_MOVIE_ORCHESTRATOR", "mayavi_tool_oneclick"),
    StudioToolLink("मूवी ट्रांसफ़ॉर्म M73", "MOVIE_TRANSFORMATION_STUDIO", "mayavi_tool_m73"),
    StudioToolLink("ग्लोबल प्रीमियर", "GLOBAL_PREMIERE", "mayavi_tool_premiere"),
    StudioToolLink("मार्केटिंग व आय", "MARKETING_REVENUE", "mayavi_tool_marketing"),
    StudioToolLink("ट्रेज़री M68 (90/10)", "TREASURY_M68", "mayavi_tool_treasury"),
    StudioToolLink("Empire OS", "EMPIRE_OS", "mayavi_tool_empire"),
    StudioToolLink("PaAbXstreem OTT", "PAABXSTREEM_OTT", "mayavi_tool_ott"),
    StudioToolLink("पार्टनरशिप", "GLOBAL_PARTNERSHIPS", "mayavi_tool_partners")
)

/**
 * Futuristic Next-Gen Mayavi All-Rounder Command Card:
 *  - Tab 0: Real 7-sensor hardware telemetry, Canvas waveform, tilt horizon & compass radar.
 *  - Tab 1: Foreground user-armed Anti-Theft / Motion Alert Guard (zero covert recording).
 *  - Tab 2: Live Gemini Creative Idea Maker (Firebase.ai) + Weighted Decision Matrix Engine.
 *  - Tab 3: All-Total-Tools verified launcher hub pointing to real studio routes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MayaviAllRounderCommandCard(
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val sensorHub = remember(ctx) { MayaviHardwareSensorHub(ctx.applicationContext) }
    val aiService = remember { GeminiMayaviIdeaAndDecisionService() }

    val capabilities by sensorHub.capabilities.collectAsState()
    val telemetry by sensorHub.telemetry.collectAsState()
    val guardState by sensorHub.guardState.collectAsState()
    val alertLog by sensorHub.alertLog.collectAsState()
    val activeAlert by sensorHub.activeAlertBanner.collectAsState()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var ideaDomain by rememberSaveable { mutableStateOf(CreativeDomain.FILM_CINEMA) }
    var ideaLanguage by rememberSaveable { mutableStateOf("hi") }
    var ideaPrompt by rememberSaveable { mutableStateOf("Odisha coastal sci-fi short film under ₹0.00") }
    var isAiBusy by rememberSaveable { mutableStateOf(false) }
    var ideaStatusNote by rememberSaveable { mutableStateOf("") }
    var ideaBatch by remember { mutableStateOf<CreativeIdeaBatch?>(null) }

    var decisionQuestion by rememberSaveable { mutableStateOf("Next weekly priority for BIKASH AI STUDIO") }
    var optALabel by rememberSaveable { mutableStateOf("Release free short film teaser using local editing") }
    var optBLabel by rememberSaveable { mutableStateOf("Upgrade billing and buy GPU cluster") }
    var optCLabel by rememberSaveable { mutableStateOf("Prepare multilingual Odia/Hindi captions & trailer") }
    var decisionResult by remember { mutableStateOf<DecisionMatrixResult?>(null) }
    var aiDecisionNote by rememberSaveable { mutableStateOf("") }

    DisposableEffect(sensorHub) {
        onDispose { sensorHub.stop() }
    }

    val headerGradient = Brush.linearGradient(
        colors = listOf(
            if (activeAlert != null) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
        )
    )

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("mayavi_all_rounder_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerGradient)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Hero Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (activeAlert != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                ) {
                    Icon(
                        imageVector = if (activeAlert != null) Icons.Default.Warning else Icons.Default.AutoAwesome,
                        contentDescription = "Mayavi Next-Gen All-Rounder AI Command Center",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(8.dp).size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "मायावी Next-Gen • All-Rounder AI",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "7 सेंसर (${capabilities.availableCount}/7) • Theft Guard • आइडिया व डिसीजन • ₹0.00",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when {
                        activeAlert != null -> MaterialTheme.colorScheme.error
                        guardState.armed -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                ) {
                    Text(
                        text = when {
                            activeAlert != null -> "ALERT"
                            guardState.armed -> "ARMED"
                            telemetry.isListening -> "LIVE"
                            else -> "READY"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            activeAlert != null -> MaterialTheme.colorScheme.onError
                            guardState.armed -> MaterialTheme.colorScheme.onTertiaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Active Tamper Alert Banner (visible from ANY tab)
            AnimatedVisibility(visible = activeAlert != null, enter = fadeIn(spring()), exit = fadeOut(spring())) {
                activeAlert?.let { alert ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().testTag("mayavi_active_alert_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Anti-theft motion alert triggered",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alert.messageHi, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                                Text(alert.messageEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                            OutlinedButton(
                                onClick = { sensorHub.dismissAlertBanner() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("OK", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 4-Tab Futuristic Selector (FlowRow keeps all 4 tabs visible on compact phones)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("सेंसर Motion", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Sensors, contentDescription = "Sensors tab", modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("mayavi_tab_sensors")
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Thief Guard", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Security, contentDescription = "Anti-theft guard tab", modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("mayavi_tab_guard")
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("आइडिया व डिसीजन", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Lightbulb, contentDescription = "Idea maker and decision tab", modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("mayavi_tab_brain")
                )
                FilterChip(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    label = { Text("All Total Tools", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Apps, contentDescription = "All tools launcher tab", modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("mayavi_tab_tools")
                )
            }

            HorizontalDivider()

            when (selectedTab) {
                0 -> SensorsMotionSection(
                    capabilities = capabilities,
                    telemetry = telemetry,
                    thresholdMs2 = guardState.sensitivity.linearAccelThresholdMs2,
                    isArmed = guardState.armed,
                    isAlertActive = activeAlert != null,
                    onToggleListen = {
                        if (telemetry.isListening) sensorHub.stop() else sensorHub.start()
                    }
                )
                1 -> AntiTheftGuardSection(
                    armed = guardState.armed,
                    sensitivity = guardState.sensitivity,
                    alertLogCount = alertLog.size,
                    recentAlerts = alertLog.take(5).map { "${it.triggerType.labelHi} — ${it.messageEn}" },
                    onToggleArm = {
                        if (guardState.armed) sensorHub.disarmTheftGuard()
                        else sensorHub.armTheftGuard(guardState.sensitivity)
                    },
                    onSelectSensitivity = { sensorHub.setGuardSensitivity(it) },
                    onClearAlerts = { sensorHub.clearAlerts() }
                )
                2 -> IdeaAndDecisionSection(
                    domain = ideaDomain,
                    language = ideaLanguage,
                    prompt = ideaPrompt,
                    isBusy = isAiBusy,
                    statusNote = ideaStatusNote,
                    ideaBatch = ideaBatch,
                    decisionQuestion = decisionQuestion,
                    optALabel = optALabel,
                    optBLabel = optBLabel,
                    optCLabel = optCLabel,
                    decisionResult = decisionResult,
                    aiDecisionNote = aiDecisionNote,
                    onSelectDomain = { ideaDomain = it },
                    onSelectLanguage = { ideaLanguage = it },
                    onPromptChange = { ideaPrompt = it },
                    onGenerateIdeas = {
                        isAiBusy = true
                        ideaStatusNote = "Firebase AI Logic (Gemini) से विचार तैयार हो रहे हैं…"
                        scope.launch {
                            when (val res = aiService.generateCreativeIdeas(ideaDomain, ideaPrompt, ideaLanguage, telemetry.compactContextSummary())) {
                                is MayaviAiResult.Success -> {
                                    ideaBatch = res.data
                                    ideaStatusNote = "तैयार (${res.modelUsed}) • ₹0.00"
                                }
                                is MayaviAiResult.BlockedByPolicy -> ideaStatusNote = res.reason
                                is MayaviAiResult.Unavailable -> ideaStatusNote = res.reason
                                is MayaviAiResult.Error -> ideaStatusNote = res.message
                            }
                            isAiBusy = false
                        }
                    },
                    onQuestionChange = { decisionQuestion = it },
                    onOptAChange = { optALabel = it },
                    onOptBChange = { optBLabel = it },
                    onOptCChange = { optCLabel = it },
                    onRunDecisionMatrix = {
                        val matrix = MayaviDecisionMatrixEngine.evaluate(
                            question = decisionQuestion,
                            options = listOf(
                                DecisionOptionInput("opt_a", optALabel, 8, 10, 9, 9, 9, estimatedCostInr = 0.0),
                                DecisionOptionInput("opt_b", optBLabel, 9, 2, 5, 4, 7, estimatedCostInr = 2500.0),
                                DecisionOptionInput("opt_c", optCLabel, 8, 10, 10, 8, 9, estimatedCostInr = 0.0)
                            ),
                            zeroCostCapActive = true
                        )
                        decisionResult = matrix
                        aiDecisionNote = ""
                    },
                    onAskGeminiDecision = {
                        val currentMatrix = decisionResult ?: return@IdeaAndDecisionSection
                        isAiBusy = true
                        scope.launch {
                            aiDecisionNote = when (val res = aiService.explainDecisionWithGemini(currentMatrix, ideaLanguage)) {
                                is MayaviAiResult.Success -> "${res.data} (${res.modelUsed})"
                                is MayaviAiResult.BlockedByPolicy -> res.reason
                                is MayaviAiResult.Unavailable -> res.reason
                                is MayaviAiResult.Error -> res.message
                            }
                            isAiBusy = false
                        }
                    },
                    onOpenRoute = onOpenRoute
                )
                else -> AllTotalToolsSection(onOpenRoute = onOpenRoute)
            }
        }
    }
}

@Composable
private fun SensorsMotionSection(
    capabilities: com.example.mayavinextgen.SensorSuiteCapabilities,
    telemetry: com.example.mayavinextgen.LiveSensorTelemetry,
    thresholdMs2: Float,
    isArmed: Boolean,
    isAlertActive: Boolean,
    onToggleListen: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MayaviGlassKpiTile("Motion Δ", "${"%.2f".format(telemetry.linearMotionDeltaMs2)} m/s²", Modifier.weight(1f))
            MayaviGlassKpiTile("Gyro", "${"%.2f".format(telemetry.gyroAngularSpeedRadS)} rad/s", Modifier.weight(1f))
            MayaviGlassKpiTile("Status", telemetry.motionStateLabelEn.take(12), Modifier.weight(1f))
        }
        MotionWaveformCanvas(
            samples = telemetry.waveformHistory,
            thresholdMs2 = thresholdMs2,
            isArmed = isArmed,
            isAlertActive = isAlertActive
        )
        TiltHorizonAndCompassRow(telemetry = telemetry)
        SensorCapabilityBadgeRow(capabilities = capabilities)
        FilledTonalButton(
            onClick = onToggleListen,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mayavi_sensor_toggle_btn")
        ) {
            Icon(
                imageVector = if (telemetry.isListening) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = if (telemetry.isListening) "Stop hardware sensors" else "Start hardware sensors",
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (telemetry.isListening) "सेंसर स्ट्रीम रोकें (Stop)" else "लाइव सेंसर शुरू करें (Start)",
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AntiTheftGuardSection(
    armed: Boolean,
    sensitivity: GuardSensitivity,
    alertLogCount: Int,
    recentAlerts: List<String>,
    onToggleArm: () -> Unit,
    onSelectSensitivity: (GuardSensitivity) -> Unit,
    onClearAlerts: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "फोरग्राउंड Anti-Theft / Movement Guard: चालू करने पर अगर कोई डिवाइस उठाता है, हिलाता है या पॉकेट से निकालता है, तो तुरंत वाइब्रेशन और स्क्रीन अलर्ट मिलता है। कोई गुप्त रिकॉर्डिंग नहीं।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            GuardSensitivity.entries.forEach { level ->
                FilterChip(
                    selected = sensitivity == level,
                    onClick = { onSelectSensitivity(level) },
                    label = { Text("${level.labelHi} (${level.linearAccelThresholdMs2} m/s²)", maxLines = 1) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("mayavi_guard_sens_${level.name.lowercase()}")
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onToggleArm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (armed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mayavi_guard_arm_btn")
            ) {
                Icon(Icons.Default.Security, contentDescription = "Toggle anti-theft guard", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (armed) "गार्ड बंद करें (Disarm)" else "गार्ड चालू करें (Arm)", maxLines = 1)
            }
            if (alertLogCount > 0) {
                OutlinedButton(
                    onClick = onClearAlerts,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("mayavi_guard_clear_btn")
                ) {
                    Text("साफ़", maxLines = 1)
                }
            }
        }
        if (recentAlerts.isEmpty()) {
            Text(
                text = "अलर्ट लॉग खाली है ($alertLogCount घटनाएँ)।",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            recentAlerts.forEach { msg ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IdeaAndDecisionSection(
    domain: CreativeDomain,
    language: String,
    prompt: String,
    isBusy: Boolean,
    statusNote: String,
    ideaBatch: CreativeIdeaBatch?,
    decisionQuestion: String,
    optALabel: String,
    optBLabel: String,
    optCLabel: String,
    decisionResult: DecisionMatrixResult?,
    aiDecisionNote: String,
    onSelectDomain: (CreativeDomain) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onPromptChange: (String) -> Unit,
    onGenerateIdeas: () -> Unit,
    onQuestionChange: (String) -> Unit,
    onOptAChange: (String) -> Unit,
    onOptBChange: (String) -> Unit,
    onOptCChange: (String) -> Unit,
    onRunDecisionMatrix: () -> Unit,
    onAskGeminiDecision: () -> Unit,
    onOpenRoute: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("क्रिएटिव आइडिया मेकर (Firebase AI Logic • Gemini)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("hi" to "हिंदी", "en" to "English", "or" to "ଓଡ଼ିଆ").forEach { (code, label) ->
                FilterChip(
                    selected = language == code,
                    onClick = { onSelectLanguage(code) },
                    label = { Text(label, maxLines = 1) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CreativeDomain.entries.forEach { d ->
                FilterChip(
                    selected = domain == d,
                    onClick = { onSelectDomain(d) },
                    label = { Text(d.titleHi, maxLines = 1) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        OutlinedTextField(
            value = prompt,
            onValueChange = onPromptChange,
            label = { Text("विषय / Idea Brief") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("mayavi_idea_prompt_input")
        )
        FilledTonalButton(
            onClick = onGenerateIdeas,
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mayavi_generate_ideas_btn")
        ) {
            if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text("3 जीनियस आइडिया बनाएं (Gemini)", maxLines = 1)
        }
        if (statusNote.isNotBlank()) {
            Text(statusNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ideaBatch?.ideas?.forEach { idea ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(idea.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(idea.logline, style = MaterialTheme.typography.bodySmall)
                    Text("Hook: ${idea.visualOrSoundHook}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    OutlinedButton(
                        onClick = { onOpenRoute(idea.suggestedRouteId) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("स्टूडियो में खोलें (${idea.suggestedRouteId})", maxLines = 1)
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text("डिसीजन मेकर (Weighted Matrix + 7 मालिक गेट)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = decisionQuestion,
            onValueChange = onQuestionChange,
            label = { Text("निर्णय प्रश्न") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(value = optALabel, onValueChange = onOptAChange, label = { Text("विकल्प A (₹0.00)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = optBLabel, onValueChange = onOptBChange, label = { Text("विकल्प B (₹2500 / Gate #5)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = optCLabel, onValueChange = onOptCChange, label = { Text("विकल्प C (₹0.00)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onRunDecisionMatrix,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mayavi_run_decision_btn")
            ) {
                Text("विश्लेषण करें", maxLines = 1)
            }
            if (decisionResult != null) {
                OutlinedButton(
                    onClick = onAskGeminiDecision,
                    enabled = !isBusy,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Gemini तर्क", maxLines = 1)
                }
            }
        }
        decisionResult?.let { result ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("mayavi_decision_output")
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(result.summaryHi, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    result.rankings.forEach { rank ->
                        Text(
                            "#${rank.rank} ${rank.label} • ${"%.1f".format(rank.weightedScoreOutOf100)}/100 • ${rank.policyStatus}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (rank.policyStatus == "READY_ZERO_COST") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                    if (aiDecisionNote.isNotBlank()) {
                        Text(aiDecisionNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllTotalToolsSection(onOpenRoute: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "सभी 15 वास्तविक स्टूडियो AI टूल्स एक ही जगह:",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            TOTAL_STUDIO_TOOLS.forEach { tool ->
                OutlinedButton(
                    onClick = { onOpenRoute(tool.routeId) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag(tool.tag)
                ) {
                    Text(tool.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
