package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.ott40.OttContentFormat
import com.example.tier3.production.LiveCapabilityStatus
import com.example.tier3.production.OneClickMovieBrief
import com.example.tier3.production.ProductionControlCenterSection
import com.example.tier3.production.Tier32CommandCenterSnapshot
import com.example.tier3.production.Tier32MovieProductionReport
import java.util.Locale

private val FACTORY_LANGUAGES = listOf("hi" to "Hindi", "en" to "English", "or" to "Odia", "ta" to "Tamil", "te" to "Telugu")
private val FACTORY_OUTPUT_FORMATS = listOf(
    OttContentFormat.FEATURE_FILM,
    OttContentFormat.SHORT_FILM,
    OttContentFormat.WEB_SERIES,
    OttContentFormat.MICRO_DRAMA,
    OttContentFormat.DOCUMENTARY
)

/**
 * TIER 3.2 — ONE-CLICK SUPREME FULL MOVIE FACTORY & 12-SECTION PRODUCTION CONTROL CENTER.
 * Integrated directly inside the existing Supreme AI CEO Tab 8 (zero duplicate dashboards or disconnected buttons).
 */
@Composable
fun Ceo42Tier32MovieOrchestratorPanel(
    snapshot: Tier32CommandCenterSnapshot?,
    lastReport: Tier32MovieProductionReport?,
    acceptanceReport321: com.example.tier3.production.Tier321FirstFilmAcceptanceReport? = null,
    projectConcept: String,
    selectedFormat: OttContentFormat,
    isBusy: Boolean,
    onDetectCapabilities: () -> Unit,
    onLaunchOneClickFactory: (OneClickMovieBrief) -> Unit,
    onRunTier321Acceptance: () -> Unit = {},
    onResolveOwnerReview: (approved: Boolean, rightsVerified: Boolean) -> Unit
) {
    // 8 Owner Inputs (Part 1)
    var titleInput by rememberSaveable { mutableStateOf("Adya: Legacy of Dawn") }
    var conceptInput by rememberSaveable { mutableStateOf(projectConcept.ifBlank { "A young heritage guardian deciphers an ancient solar prism at Konark." }) }
    var languageCode by rememberSaveable { mutableStateOf("hi") }
    var genreInput by rememberSaveable { mutableStateOf("Cinematic Sci-Fi Drama") }
    var durationInput by rememberSaveable { mutableStateOf("90") }
    var visualStyleInput by rememberSaveable { mutableStateOf("IMAX Warm Golden Hour Anamorphic 35mm") }
    var audienceInput by rememberSaveable { mutableStateOf("Global Family & Cinema Audience") }
    var formatCode by rememberSaveable { mutableStateOf(selectedFormat.code) }

    // 12-Section Production Control Center Selector (Part 7)
    var activeSectionName by rememberSaveable { mutableStateOf(ProductionControlCenterSection.CREATE_MOVIE.name) }
    val activeSection = ProductionControlCenterSection.entries.firstOrNull { it.name == activeSectionName }
        ?: ProductionControlCenterSection.CREATE_MOVIE
    val activeFormat = FACTORY_OUTPUT_FORMATS.firstOrNull { it.code == formatCode } ?: selectedFormat

    fun buildCurrentBrief(): OneClickMovieBrief = OneClickMovieBrief(
        title = titleInput,
        storyConcept = conceptInput,
        languageCode = languageCode,
        genre = genreInput,
        approximateDurationMinutes = durationInput.toIntOrNull()?.coerceIn(1, 240) ?: activeFormat.defaultDurationMinutes,
        visualStyle = visualStyleInput,
        targetAudience = audienceInput,
        outputFormat = activeFormat
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tier32_orchestrator_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + ₹0.00 Cap Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.MovieCreation,
                        contentDescription = "Tier 3.2 Full Movie Factory Control Center",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "TIER 3.2 • Full Movie Factory (20-Stage • 12 Sections)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "₹0.00 CAP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (snapshot != null) {
                val pctStr = String.format(Locale.US, "%.1f%%", snapshot.verifiedProductionCompletionPercent)
                Text(
                    text = "Capabilities (12): LIVE=${snapshot.liveVerifiedCapabilitiesCount} • AVAILABLE=${snapshot.availableCapabilitiesCount} • CONFIGURED=${snapshot.configuredCapabilitiesCount} • BLOCKED=${snapshot.blockedCapabilitiesCount} • Verified: $pctStr",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                LinearProgressIndicator(
                    progress = { (snapshot.verifiedProductionCompletionPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = snapshot.honestCompletionExplanation,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // PART 7: 12-SECTION CONNECTED PRODUCTION CONTROL CENTER STRIP (Zero Disconnected Buttons)
            Text(
                text = "Production Control Center (12 Live Connected Sections)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("tier32_12_sections_strip")
            ) {
                items(ProductionControlCenterSection.entries, key = { it.name }) { section ->
                    FilterChip(
                        selected = activeSection == section,
                        onClick = { activeSectionName = section.name },
                        label = { Text(section.label, maxLines = 1) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("tier32_section_${section.tagSuffix}")
                    )
                }
            }

            // ACTIVE SECTION CONTENT (All 12 Sections Connected to Real State)
            when (activeSection) {
                ProductionControlCenterSection.CREATE_MOVIE -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tier32_create_movie_section")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "1. Create Movie (8 Owner Inputs -> AI CEO 20-Stage Factory)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedTextField(
                                value = titleInput,
                                onValueChange = { titleInput = it },
                                label = { Text("1. Movie Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("tier32_input_title")
                            )
                            OutlinedTextField(
                                value = conceptInput,
                                onValueChange = { conceptInput = it },
                                label = { Text("2. Story or Concept") },
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth().testTag("tier32_input_concept")
                            )
                            Text("3. Language", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(FACTORY_LANGUAGES, key = { it.first }) { (code, label) ->
                                    FilterChip(
                                        selected = languageCode == code,
                                        onClick = { languageCode = code },
                                        label = { Text(label) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("tier32_lang_$code")
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = genreInput,
                                    onValueChange = { genreInput = it },
                                    label = { Text("4. Genre") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f).testTag("tier32_input_genre")
                                )
                                OutlinedTextField(
                                    value = durationInput,
                                    onValueChange = { durationInput = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("5. Min") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.6f).testTag("tier32_input_duration")
                                )
                            }
                            OutlinedTextField(
                                value = visualStyleInput,
                                onValueChange = { visualStyleInput = it },
                                label = { Text("6. Visual Style") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("tier32_input_visual_style")
                            )
                            OutlinedTextField(
                                value = audienceInput,
                                onValueChange = { audienceInput = it },
                                label = { Text("7. Target Audience") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("tier32_input_audience")
                            )
                            Text("8. Output Format", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(FACTORY_OUTPUT_FORMATS, key = { it.code }) { fmt ->
                                    FilterChip(
                                        selected = activeFormat == fmt,
                                        onClick = { formatCode = fmt.code },
                                        label = { Text(fmt.label, maxLines = 1) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("tier32_fmt_${fmt.code}")
                                    )
                                }
                            }
                        }
                    }
                }

                ProductionControlCenterSection.PRODUCTION_PLAN -> {
                    FactorySectionCard(
                        title = "2. Automated Production Plan",
                        tag = "tier32_production_plan_section"
                    ) {
                        val plan = lastReport?.productionPlan
                        if (plan == null) {
                            Text("Launch a movie in Section 1 to auto-generate the AI CEO 20-Stage Production Plan.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text(plan.summaryEnglish, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(plan.summaryHindi, style = MaterialTheme.typography.bodySmall)
                            Text("Departments (${plan.assignedDepartments.size}): ${plan.assignedDepartments.joinToString { it.displayName }}", style = MaterialTheme.typography.labelSmall)
                            plan.requiredProviders.forEach { prov ->
                                Text("• $prov", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                ProductionControlCenterSection.STORY_AND_SCREENPLAY -> {
                    FactorySectionCard(
                        title = "3. Story & Screenplay (Room Persisted)",
                        tag = "tier32_story_screenplay_section"
                    ) {
                        if (lastReport == null) {
                            Text("No active story yet — run One-Click Full Movie Factory to generate Story & Screenplay.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("Synopsis: ${lastReport.storySynopsis}", style = MaterialTheme.typography.bodySmall)
                            lastReport.screenplaySummaries.forEach { line ->
                                Text("• $line", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                ProductionControlCenterSection.CHARACTER_DNA -> {
                    FactorySectionCard(
                        title = "4. Character DNA (8-Pillar Consistency)",
                        tag = "tier32_character_dna_section"
                    ) {
                        val cont = lastReport?.continuityReport
                        if (cont == null) {
                            Text("Run One-Click Movie Factory to lock 8-pillar Character DNA profiles.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text(
                                text = "Measurable Consistency Score: ${String.format(Locale.US, "%.1f%%", cont.measurableConsistencyScorePercent)} • Visual GPU Ref Verified=${cont.visualReferenceVerified}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(cont.honestConsistencyDisclaimer, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            cont.characters.forEach { c ->
                                Text(
                                    text = "• ${c.name} (${c.ageRepresentation}) | Voice=${c.voiceProfileId} | Costume=${c.costumeSpec} | Expressions=${c.expressionsRange.joinToString()}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                ProductionControlCenterSection.SCENE_AND_SHOT_MANAGER -> {
                    FactorySectionCard(
                        title = "5. Scene & Shot Manager",
                        tag = "tier32_scene_shots_section"
                    ) {
                        val scenes = lastReport?.continuityReport?.scenes.orEmpty()
                        if (scenes.isEmpty()) {
                            Text("No scenes scheduled yet.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            scenes.forEach { sc ->
                                Text(
                                    text = "Scene ${sc.sceneNumber}: ${sc.sceneTitle} @ ${sc.location} (${sc.shotCount} shots) • ${sc.cameraStyle} • ${sc.lightingProfile}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                ProductionControlCenterSection.MEDIA_GENERATION -> {
                    FactorySectionCard(
                        title = "6. Real Media Generation & Health-Gated Providers",
                        tag = "tier32_media_gen_section"
                    ) {
                        val providers = lastReport?.providerVerifications ?: snapshot?.providers.orEmpty()
                        providers.forEach { p ->
                            Text("• ${p.displayName} [${p.status.label}] — Auth=${p.authenticated} • ${p.freeQuotaSummary}", style = MaterialTheme.typography.labelSmall)
                        }
                        if (lastReport != null) {
                            Text(
                                text = "Verified GPU Jobs Completed: ${lastReport.actualGpuJobsCompleted} (Zero fake images/videos ever accepted)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                ProductionControlCenterSection.VOICE_AND_MUSIC -> {
                    FactorySectionCard(
                        title = "7. Voice, Music & PCM Audio Mixing",
                        tag = "tier32_voice_music_section"
                    ) {
                        val m = lastReport?.editingAndMediaReport
                        if (m == null) {
                            Text("Run pipeline to synthesize Dialogue WAV, BGM WAV, Mixed Master WAV & SRT subtitles.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("• Dialogue WAV SHA: ${m.audioTrackSha256?.take(16) ?: "N/A"}", style = MaterialTheme.typography.labelSmall)
                            Text("• BGM Score WAV SHA: ${m.bgmTrackSha256?.take(16) ?: "N/A"}", style = MaterialTheme.typography.labelSmall)
                            Text("• SFX Foley WAV SHA: ${m.sfxTrackSha256?.take(16) ?: "N/A"}", style = MaterialTheme.typography.labelSmall)
                            Text("• Mixed Master WAV SHA: ${m.mixedMasterAudioSha256?.take(16) ?: "N/A"}", style = MaterialTheme.typography.labelSmall)
                            Text("• Subtitles SRT: ${m.subtitleSrtPath ?: "N/A"}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                ProductionControlCenterSection.EDITING_AND_RENDERING -> {
                    FactorySectionCard(
                        title = "8. Automatic Editing, Color Grading & MP4 Rendering",
                        tag = "tier32_editing_render_section"
                    ) {
                        val m = lastReport?.editingAndMediaReport
                        if (m == null) {
                            Text("Run pipeline to assemble timeline, apply Color LUT, and verify H.264/AAC MP4 render.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("Scene Order=${m.sceneOrderingVerified} (${m.orderedSceneNumbers}) • Color LUT SHA=${m.colorGradingLutSha256?.take(12) ?: "N/A"}", style = MaterialTheme.typography.labelSmall)
                            Text("H.264=${m.h264VideoEncoded} • AAC=${m.aacAudioEncoded} • MP4 Valid=${m.mp4ContainerValid} • RenderStatus=${m.renderStatus.label}", style = MaterialTheme.typography.labelSmall)
                            Text("ExoPlayer Playback=${m.playbackVerified} (${m.playbackDetail})", style = MaterialTheme.typography.labelSmall)
                            Text("Gallery Export=${m.galleryExported} (${m.galleryDetail})", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                ProductionControlCenterSection.QUALITY_CONTROL -> {
                    FactorySectionCard(
                        title = "9. Quality Control (9 Automated Acceptance Checks)",
                        tag = "tier32_qc_section"
                    ) {
                        val qa = lastReport?.qualityReport
                        if (qa == null) {
                            Text("Run pipeline to inspect all 9 Quality Control acceptance checks & department rework tickets.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("${qa.summaryEnglish} (${qa.reworkTickets.size} rework routed)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            qa.checks.forEach { ch ->
                                Text(
                                    text = "${if (ch.passed) "PASS" else "REWORK"} • ${ch.title} [${ch.responsibleDepartment.displayName}]",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                ProductionControlCenterSection.PRODUCTION_TIMELINE -> {
                    FactorySectionCard(
                        title = "10. Complete 20-Stage Production Timeline & Handoffs",
                        tag = "tier32_timeline_section"
                    ) {
                        if (lastReport == null) {
                            Text("No active timeline — launch a movie to inspect all 20 sequential stages & 19 handoffs.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("Stages: ${lastReport.completedStagesCount}/20 Completed • Handoffs: ${lastReport.stageHandoffs.size}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            lastReport.stages.forEach { st ->
                                Text(
                                    text = "${st.stage.stepNumber}. ${st.stage.title} [${st.outcome.label} | ${st.truthStatus.label}] (${st.department.displayName})",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                ProductionControlCenterSection.TASK_QUEUE -> {
                    FactorySectionCard(
                        title = "11. Autonomous AI CEO Task Queue & Dependencies",
                        tag = "tier32_task_queue_section"
                    ) {
                        if (lastReport == null) {
                            Text("No queued factory tasks yet.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("Orchestrated Brain Tasks: ${lastReport.stages.count { it.orchestratedTaskId != null }}/20 • Blockers: ${lastReport.escalatedBlockers.size}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            lastReport.stages.take(8).forEach { st ->
                                Text(
                                    text = "• Task ${st.orchestratedTaskId ?: "N/A"} -> ${st.department.displayName} (${st.stage.title}): ${st.outcome.label}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                ProductionControlCenterSection.FINAL_MOVIE_LIBRARY -> {
                    FactorySectionCard(
                        title = "12. Final Movie Library (Strict Final Rule)",
                        tag = "tier32_movie_library_section"
                    ) {
                        val lib = snapshot?.movieLibrary.orEmpty()
                        if (lib.isEmpty()) {
                            Text("Library empty — no movies generated yet. A movie is only marked COMPLETE when a real MP4 is rendered, validated, played & exported.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            lib.forEach { entry ->
                                Text(
                                    text = "• ${entry.title} (${entry.format.label}) — ${entry.completedStagesCount}/${entry.totalStagesCount} stages • MP4=${entry.mp4Validated} • Played=${entry.playbackVerified} • Exported=${entry.galleryExported} • CompleteMovie=${entry.completeMovieGenerated} [${entry.truthStatus.label}] • ₹${String.format(Locale.US, "%.2f", entry.actualCostInr)}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            // PRIMARY 48dp ACTION BUTTONS (Always Wired & Reachable)
            Button(
                onClick = { onLaunchOneClickFactory(buildCurrentBrief()) },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("tier32_launch_production_button")
            ) {
                Icon(Icons.Default.MovieCreation, contentDescription = "Launch 20-Stage Full Movie Factory", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Launch 20-Stage Full Movie Factory (${activeFormat.label} • ₹0.00)")
            }

            OutlinedButton(
                onClick = onDetectCapabilities,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("tier32_detect_capabilities_button")
            ) {
                Icon(Icons.Default.Radar, contentDescription = "Detect Live Capabilities & Verify Providers", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Detect 12 Live Capabilities & Verify Providers")
            }

            OutlinedButton(
                onClick = onRunTier321Acceptance,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("tier321_run_acceptance_button")
            ) {
                Icon(Icons.Default.Verified, contentDescription = "Run Tier 3.2.1 First Cinematic Film Acceptance", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Run Tier 3.2.1 First Cinematic Film Acceptance (₹0.00)")
            }

            if (acceptanceReport321 != null) {
                Surface(
                    color = if (acceptanceReport321.genuineCinematicAcceptancePassed) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tier321_acceptance_card")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "TIER 3.2.1 Acceptance: ${if (acceptanceReport321.genuineCinematicAcceptancePassed) "LIVE VERIFIED PASS" else "INCOMPLETE / BLOCKED"} • Env=${acceptanceReport321.runtimeEnvironment} • Cost=₹${String.format(Locale.US, "%.2f", acceptanceReport321.actualCostInr)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "GPU=${acceptanceReport321.gpuDeploymentStatus.label} • Image=${acceptanceReport321.imageInferenceStatus.label} • Video=${acceptanceReport321.videoGenerationStatus.label} • MP4=${acceptanceReport321.mp4RenderStatus.label} • ExoPlayer=${acceptanceReport321.exoPlayerPlaybackVerified} • Gallery=${acceptanceReport321.galleryExportVerified}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = "Continuity=${String.format(Locale.US, "%.1f%%", acceptanceReport321.characterContinuityScorePercent)} • 20-Stage Ledger=${acceptanceReport321.stageLedger.size} rows • Verified=${String.format(Locale.US, "%.1f%%", acceptanceReport321.verifiedCompletionPercent)}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = acceptanceReport321.summaryHindi,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // LIVE 12-CAPABILITY MATRIX SUMMARY
            val caps = lastReport?.capabilityMatrix ?: snapshot?.capabilities.orEmpty()
            if (caps.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tier32_capability_matrix")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "12-Capability Live Status Matrix (Honest Separation)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        caps.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "• ${item.capability.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                CapabilityStatusBadge(item.status)
                            }
                        }
                    }
                }
            }

            // LIVE RUN SUMMARY CARDS (Always visible after execution for fast AI CEO inspection)
            if (lastReport != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tier32_20_stages_section")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "20-Stage Factory Run: ${lastReport.title} (${lastReport.completedStagesCount}/20 Completed • ${lastReport.stageHandoffs.size} Handoffs • CompleteMovie=${lastReport.completeMovieGenerated})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(text = lastReport.progressReportHindi, style = MaterialTheme.typography.bodySmall)
                    }
                }

                // 8-Pillar Character Continuity Summary Card
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tier32_continuity_card")
                ) {
                    val cont = lastReport.continuityReport
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Verified, contentDescription = "8-Pillar Continuity Verified", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "8-Pillar Continuity: ${String.format(Locale.US, "%.1f%%", cont.measurableConsistencyScorePercent)} (VisualGPU=${cont.visualReferenceVerified})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Face=${cont.faceAndAppearanceLocked} • Voice=${cont.voiceIdentityLocked} • Costume=${cont.costumeLocked} • Age=${cont.ageRepresentationLocked} • Personality=${cont.personalityLocked} • Expressions=${cont.expressionsLocked} • Location=${cont.locationContinuityLocked} • Scene=${cont.sceneContinuityLocked}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                // Real Media & Render Truth Card
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tier32_media_verification_card")
                ) {
                    val media = lastReport.editingAndMediaReport
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Real Media & Render Truth: GPU Jobs=${lastReport.actualGpuJobsCompleted} • MP4s=${lastReport.actualMp4FilesRendered} • CompleteMovie=${lastReport.completeMovieGenerated} • Cost=₹${String.format(Locale.US, "%.2f", lastReport.actualCostInr)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "MixedWAV=${!media.mixedMasterAudioPath.isNullOrBlank()} • ColorLUT=${!media.colorGradingLutPath.isNullOrBlank()} • H.264=${media.h264VideoEncoded} • AAC=${media.aacAudioEncoded} • MP4=${media.mp4ContainerValid} • ExoPlayer=${media.playbackVerified} • Gallery=${media.galleryExported}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                // 9-Check Quality Control Card
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tier32_qa_rework_card")
                ) {
                    val qa = lastReport.qualityReport
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Quality Control: ${qa.passedCount}/${qa.totalChecks} Checks Passed • ${qa.reworkTickets.size} Rework Ticket(s) Routed",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        qa.reworkTickets.take(3).forEach { ticket ->
                            Text(
                                text = "• [${ticket.assignedDepartment.displayName}] ${ticket.reason}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Mandatory Owner Review & PaAbXstreem OTT Gate Card
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tier32_ott_owner_gate_card")
                ) {
                    val ott = lastReport.ottReleasePackage
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Security, contentDescription = "Owner Review & PaAbXstreem Gate", modifier = Modifier.size(16.dp))
                            Text(
                                text = "PaAbXstreem OTT (${ott.ottMovieId}): ${ott.releaseStatusLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Rights=${ott.rightsVerified} • Owner Approved=${ott.ownerApproved} • CompleteMovieGenerated=${lastReport.completeMovieGenerated}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onResolveOwnerReview(true, true) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("tier32_approve_owner_review_button")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Approve Owner Review & Rights", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Approve + Rights", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onResolveOwnerReview(false, false) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("tier32_reject_owner_review_button")
                            ) {
                                Text("Reject Release", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FactorySectionCard(
    title: String,
    tag: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun CapabilityStatusBadge(status: LiveCapabilityStatus) {
    val (bg, fg) = when (status) {
        LiveCapabilityStatus.LIVE_VERIFIED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        LiveCapabilityStatus.AVAILABLE -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        LiveCapabilityStatus.CONFIGURED -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurface
        LiveCapabilityStatus.SIMULATED, LiveCapabilityStatus.BLOCKED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
