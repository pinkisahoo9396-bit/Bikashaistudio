package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ott40.BigScreenTarget
import com.example.ott40.OttContentFormat
import com.example.ott40.OttReleaseMode
import com.example.ott40.PaAbXstreemCatalog
import com.example.ott40.PaAbXstreemOttViewModel
import com.example.ott40.Phase40OttUiState
import com.example.ui.components.export17.Media3MoviePreviewPlayer

/**
 * Tab 1: Autonomous AI Content Production (10 Formats), 17 Studio Department Links,
 * Micro Drama (~10m), Autonomous Daily Serial Calendar (Asia/Kolkata), and 10-Stage Film Premiere Engine.
 */
@Composable
fun Phase40OttStudiosAndCalendarTab(
    state: Phase40OttUiState,
    vm: PaAbXstreemOttViewModel,
    onOpenStudioRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var title by rememberSaveable { mutableStateOf("Mayavi Chronicles: Dawn of Kalinga") }
    var concept by rememberSaveable { mutableStateOf("An original high-stakes sci-fi drama produced by Bikash AI Studio for PaAbXstreem.") }
    var selectedFormatCode by rememberSaveable { mutableStateOf(OttContentFormat.MICRO_DRAMA.code) }
    var styleCategory by rememberSaveable { mutableStateOf("BOLLYWOOD") }
    var genre by rememberSaveable { mutableStateOf("Sci-Fi Thriller") }
    var langCode by rememberSaveable { mutableStateOf("hi") }
    var durationText by rememberSaveable { mutableStateOf("10") }
    var episodeCountText by rememberSaveable { mutableStateOf("12") }
    var releaseTimeText by rememberSaveable { mutableStateOf("20:00") }
    var timezoneText by rememberSaveable { mutableStateOf("Asia/Kolkata") }

    val selectedFormat = OttContentFormat.entries.find { it.code == selectedFormatCode } ?: OttContentFormat.MICRO_DRAMA

    LazyColumn(
        modifier = modifier.testTag("ott40_studios_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Autonomous AI Content Production Studio (10 Formats)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "BIKASH AI STUDIO creates the content -> PAABXSTREEM schedules, localizes, checks QC/rights, and distributes it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(OttContentFormat.entries) { fmt ->
                            FilterChip(
                                selected = fmt.code == selectedFormatCode,
                                onClick = {
                                    selectedFormatCode = fmt.code
                                    durationText = fmt.defaultDurationMinutes.toString()
                                },
                                label = { Text(fmt.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Production Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("ott40_prod_title_input")
                    )
                    OutlinedTextField(
                        value = concept,
                        onValueChange = { concept = it },
                        label = { Text("Concept / Story Arc / Premise") },
                        modifier = Modifier.fillMaxWidth().testTag("ott40_prod_concept_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = genre,
                            onValueChange = { genre = it },
                            label = { Text("Genre") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = langCode,
                            onValueChange = { langCode = it },
                            label = { Text("Primary Lang") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = durationText,
                            onValueChange = { durationText = it.filter(Char::isDigit) },
                            label = { Text("Duration (min)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = episodeCountText,
                            onValueChange = { episodeCountText = it.filter(Char::isDigit) },
                            label = { Text("Episodes") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = releaseTimeText,
                            onValueChange = { releaseTimeText = it },
                            label = { Text("Daily Time (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = timezoneText,
                            onValueChange = { timezoneText = it },
                            label = { Text("Timezone") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("BOLLYWOOD", "HOLLYWOOD", "REGIONAL", "ORIGINAL")) { st ->
                            FilterChip(
                                selected = styleCategory == st,
                                onClick = { styleCategory = st },
                                label = { Text(st) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            vm.launchProduction(
                                title = title,
                                concept = concept,
                                format = selectedFormat,
                                styleCategory = styleCategory,
                                genre = genre,
                                primaryLanguageCode = langCode,
                                episodeDurationMinutes = durationText.toIntOrNull() ?: selectedFormat.defaultDurationMinutes,
                                plannedEpisodesCount = episodeCountText.toIntOrNull() ?: 10,
                                dailyReleaseTime = releaseTimeText,
                                timezoneId = timezoneText
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ott40_launch_production_button")
                    ) {
                        Text("Launch ${selectedFormat.label} in PaAbXstreem & Bikash AI Studio")
                    }
                }
            }
        }

        // Global Film Premiere Engine (10-Stage Pipeline)
        item {
            Text("Global Film Premiere Engine (10-Stage Release Sequence)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(state.movies, key = { it.movieId }) { movie ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(movie.title, fontWeight = FontWeight.Bold)
                    Text(
                        "Stage ${movie.premiereStageIndex}/10: ${movie.premiereStageLabel} • Rights Verified: ${movie.rightsVerified}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Status: ${movie.productionStatus} • Live CDN Stream: ${if (movie.liveStreamAvailable) "ACTIVE" else "NOT CONNECTED"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { vm.advanceFilmPremiere(movie.movieId) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ott40_advance_premiere_${movie.movieId}")
                    ) {
                        Text("Advance Premiere Stage")
                    }
                }
            }
        }

        // Separate Film Premiere vs Daily Serial / Micro Drama Calendars
        item {
            Text("Separate Release Calendars (Film Premieres & Daily Serials)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(state.releaseCalendar, key = { it.calendarId }) { cal ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${cal.calendarType.replace("_", " ")} • ${cal.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(cal.contentTitle, fontWeight = FontWeight.Bold)
                    Text("${cal.milestoneLabel} • ${cal.localReleaseTime} (${cal.timezoneId}) • Owner Approved: ${cal.ownerApproved}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { vm.rescheduleCalendar(cal.calendarId, "21:00", "Asia/Kolkata", delayDays = 1, holidayAdjusted = true, emergency = false) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Holiday +1d") }
                        OutlinedButton(
                            onClick = { vm.rescheduleCalendar(cal.calendarId, "20:00", "UTC", delayDays = 2, holidayAdjusted = false, emergency = true) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Emergency Reschedule") }
                    }
                }
            }
        }

        // 17 Coordinated Studio Departments
        item {
            Text("17 Coordinated AI Production Departments (BIKASH AI STUDIO)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(PaAbXstreemCatalog.COORDINATED_17_PRODUCTION_DEPARTMENTS, key = { it.roleNumber }) { dept ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${dept.roleNumber}. ${dept.roleTitle}", fontWeight = FontWeight.SemiBold)
                        Text(dept.responsibility, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(
                        onClick = { onOpenStudioRoute(dept.linkedStudioRouteKey) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("Open") }
                }
            }
        }
    }
}

/**
 * Tab 2: Global Multi-Language Engine (14+ Modular Adapters with Strict Asset/QC Honesty Guard)
 * & Legal Compliance / Copyright / Age Ratings / Moderation.
 */
@Composable
fun Phase40LanguagesAndRightsTab(
    state: Phase40OttUiState,
    vm: PaAbXstreemOttViewModel,
    modifier: Modifier = Modifier
) {
    var customCode by rememberSaveable { mutableStateOf("de") }
    var customName by rememberSaveable { mutableStateOf("German") }
    var customNative by rememberSaveable { mutableStateOf("Deutsch") }

    LazyColumn(
        modifier = modifier.testTag("ott40_languages_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Global Multi-Language Engine (14 Initial + Modular Adapters)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Honesty Guard: A language version is NEVER marked COMPLETED_VERIFIED unless actual audio/subtitle assets exist and pass QC.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customCode,
                            onValueChange = { customCode = it },
                            label = { Text("ISO Code") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("Language") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customNative,
                            onValueChange = { customNative = it },
                            label = { Text("Native") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            vm.addCustomLanguageAdapter(
                                code = customCode,
                                name = customName,
                                nativeLabel = customNative,
                                regionsCsv = "GLOBAL",
                                contentId = state.movies.firstOrNull()?.movieId
                            )
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ott40_add_lang_adapter_button")
                    ) {
                        Text("Add Modular Language Adapter")
                    }
                }
            }
        }

        items(state.languages.take(20), key = { it.langVersionId }) { lang ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${lang.languageName} (${lang.nativeLabel}) [${lang.languageCode.uppercase()}]", fontWeight = FontWeight.Bold)
                    Text(
                        "Status: ${lang.completionStatus} • Audio: ${lang.audioAssetExists} • Subs: ${lang.subtitleAssetExists} • QC: ${lang.qcPassed}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { vm.verifyLanguageVersion(lang.langVersionId, audioExists = false, subsExist = true, qcPassed = true) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Verify Subs Only") }
                        OutlinedButton(
                            onClick = { vm.verifyLanguageVersion(lang.langVersionId, audioExists = false, subsExist = false, qcPassed = true) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Test Missing-Asset Guard") }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Copyright Verification, Age Ratings & Moderation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(state.contentRights, key = { it.rightsId }) { rights ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(rights.contentTitle, fontWeight = FontWeight.Bold)
                    Text(
                        "Status: ${rights.status} • Rating: ${rights.ageRating} • Regions: ${rights.allowedRegionsCsv} • Owner Signed: ${rights.ownerSignedOff}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.verifyRights(rights.contentId, copyrightOk = true, licensesOk = true, ownerSigned = true, ageRating = rights.ageRating) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Owner Verify Original Rights") }
                        OutlinedButton(
                            onClick = { vm.verifyRights(rights.contentId, copyrightOk = false, licensesOk = false, ownerSigned = false, ageRating = rights.ageRating) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Flag Copyright Risk") }
                    }
                }
            }
        }
    }
}

/**
 * Tab 3: Big Screen & Digital Cinema Experience (Android TV, Google TV, Smart TV, Web, Projector Cinema,
 * Future Digital Movie Hall Honest Disclosure) + Autonomous OTT Release Manager.
 */
@Composable
fun Phase40ReleaseAndBigScreenTab(
    state: Phase40OttUiState,
    vm: PaAbXstreemOttViewModel,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag("ott40_big_screen_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth().testTag("ott40_big_screen_cinema_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Big Screen & Digital Cinema Experience", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Text("Now Previewing: ${state.activeBigScreenTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Target: ${state.selectedBigScreenTarget.displayName} [${state.selectedBigScreenTarget.readinessStatus}]",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Audio: ${state.activeBigScreenAudioLang.uppercase()} • Subtitles: ${state.activeBigScreenSubtitleLang.uppercase()} • Quality: ${state.activeBigScreenQuality}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        state.selectedBigScreenTarget.capabilitiesNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val verifiedPlayableMovies = state.movies.filter { state.verifiedLocalMp4ByMovieId.containsKey(it.movieId) }
                    if (verifiedPlayableMovies.isNotEmpty()) {
                        Text(
                            "Verified Studio MP4 Premieres Ready for ExoPlayer (${verifiedPlayableMovies.size}):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(verifiedPlayableMovies, key = { it.movieId }) { mov ->
                                FilterChip(
                                    selected = state.activeBigScreenMovieId == mov.movieId,
                                    onClick = {
                                        vm.updateBigScreenPlaybackOptions(
                                            title = mov.title,
                                            audioLang = mov.primaryLanguageCode,
                                            subtitleLang = state.activeBigScreenSubtitleLang,
                                            quality = state.activeBigScreenQuality,
                                            contentId = mov.movieId
                                        )
                                    },
                                    label = { Text("▶ ${mov.title}") },
                                    modifier = Modifier.testTag("ott40_play_verified_${mov.movieId}")
                                )
                            }
                        }
                    }
                    if (!state.activeBigScreenMp4Path.isNullOrBlank()) {
                        Media3MoviePreviewPlayer(
                            mp4PathOrUri = state.activeBigScreenMp4Path,
                            movieTitle = state.activeBigScreenTitle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ott40_verified_exoplayer")
                        )
                    } else {
                        Text(
                            "No verified local MP4 rendered for '${state.activeBigScreenTitle}' yet (Global CDN streaming is NOT CONNECTED). Run One-Click Movie Production in Supreme AI CEO or Phase 25 to render & play directly here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("ott40_no_verified_mp4_notice")
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BigScreenTarget.entries) { target ->
                            FilterChip(
                                selected = state.selectedBigScreenTarget == target,
                                onClick = { vm.selectBigScreenTarget(target) },
                                label = { Text(target.displayName) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("1080p Adaptive Target", "4K HDR Adaptive Target", "Projector 2.39:1").forEach { q ->
                            OutlinedButton(
                                onClick = {
                                    vm.updateBigScreenPlaybackOptions(
                                        title = state.activeBigScreenTitle,
                                        audioLang = state.activeBigScreenAudioLang,
                                        subtitleLang = state.activeBigScreenSubtitleLang,
                                        quality = q,
                                        contentId = state.activeBigScreenMovieId
                                    )
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text(q) }
                        }
                    }
                }
            }
        }

        item {
            Text("Autonomous OTT Release Manager (3 Operating Modes)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(OttReleaseMode.entries) { mode ->
                    FilterChip(
                        selected = state.governance?.releaseMode == mode.code,
                        onClick = { vm.setReleaseMode(mode) },
                        label = { Text(mode.displayName) }
                    )
                }
            }
        }

        items(state.episodes, key = { it.episodeId }) { ep ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(ep.title, fontWeight = FontWeight.Bold)
                    Text(
                        "Status: ${ep.productionStatus} • Video: ${ep.videoFileVerified} • Audio: ${ep.audioSyncedVerified} • Subs: ${ep.subtitlesVerified} • QC: ${ep.qcPassed} • Rights: ${ep.rightsVerified}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text("Cliffhanger: ${ep.cliffhangerHook}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { vm.markEpisodeQa(ep.episodeId, passed = true) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Verify Local QA") }
                        Button(
                            onClick = { vm.publishEpisode(ep.episodeId, ownerOverride = false) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ott40_publish_ep_${ep.episodeId}")
                        ) { Text("Evaluate & Publish") }
                    }
                }
            }
        }
    }
}
