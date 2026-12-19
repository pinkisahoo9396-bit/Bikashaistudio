package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.example.supremeceo42.CharacterReferencePhotoInput
import com.example.supremeceo42.CharacterToMovieRequest
import com.example.supremeceo42.EntertainmentContentCategory
import com.example.supremeceo42.SupremeEntertainmentIndustrySnapshot
import java.util.Locale

/**
 * MODULES 17 TO 30 — AUTONOMOUS GLOBAL ENTERTAINMENT INDUSTRY COMMAND PANEL.
 * Embedded inside Supreme AI CEO Tier 3 Control Center Tab (zero duplicate dashboards).
 * Uses zero-permission Android Photo Picker (ActivityResultContracts.PickVisualMedia)
 * for M18 character likeness input with strict consent & rights enforcement.
 */
@Composable
fun Module17To30CommandPanel(
    snapshot: SupremeEntertainmentIndustrySnapshot?,
    isBusy: Boolean,
    onRefreshIndustry: () -> Unit,
    onLaunchCharacterToMovie: (CharacterToMovieRequest) -> Unit,
    onRunDaily0600AmSchedule: () -> Unit,
    onPackageOttStreaming: (String) -> Unit
) {
    var selectedCategoryCode by rememberSaveable {
        mutableStateOf(EntertainmentContentCategory.FEATURE_FILMS.code)
    }
    val selectedCategory = EntertainmentContentCategory.entries.firstOrNull {
        it.code == selectedCategoryCode
    } ?: EntertainmentContentCategory.FEATURE_FILMS

    var titleInput by rememberSaveable { mutableStateOf("Adya: Surya Horizon") }
    var conceptInput by rememberSaveable {
        mutableStateOf("A courageous guardian unites ancient wisdom with futuristic spaceflight.")
    }
    var characterNameInput by rememberSaveable { mutableStateOf("Aarav Sen") }
    var pickedPhotoUri by rememberSaveable { mutableStateOf("") }
    var consentConfirmed by rememberSaveable { mutableStateOf(false) }
    var rightsConfirmed by rememberSaveable { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                pickedPhotoUri = uri.toString()
            }
        }
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("m17_30_industry_command_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = "Modules 17 to 30 Global Autonomous Entertainment Industry",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "MODULES 17–30 • Global Autonomous Entertainment OS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onRefreshIndustry,
                    enabled = !isBusy,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("m17_refresh_industry_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Modules 17 to 30 Snapshot",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (snapshot != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("m17_30_honest_summary_card")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = snapshot.honestSummaryHindi,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Orders=${snapshot.productionOrders.size} • QC-14=${snapshot.qc14Audits.size} • Promo(14×6)=${snapshot.promoCampaigns.size} • Languages=${snapshot.globalLanguageCount}+ • Verified Revenue=₹${String.format(Locale.US, "%.2f", snapshot.totalVerifiedRevenueInr)} • Depts Dispatched=${snapshot.department22Dispatches.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${snapshot.threeDayFeatureCadenceStatus} | ${snapshot.daily0600AmScheduleStatus}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // M17: 22-Category Content Selector + Strict 18+ Division Isolation Indicator
            Text(
                text = "M17: Select Entertainment Category (22 Global Formats)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.testTag("m17_categories_strip")
            ) {
                items(EntertainmentContentCategory.entries, key = { it.code }) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategoryCode = category.code },
                        label = { Text("${category.number}. ${category.displayEnglish}", maxLines = 1) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("m17_category_${category.code}")
                    )
                }
            }

            Surface(
                color = if (selectedCategory.isAgeRestricted18Plus) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("m17_target_division_badge")
            ) {
                Text(
                    text = if (selectedCategory.isAgeRestricted18Plus) {
                        "Isolated Target Division: MISS U TOO X (18+ KYC + Non-Explicit Mature Guard • Separated from PaAbXstreem)"
                    } else {
                        "Target Division: ${selectedCategory.targetDivisionBoundaryId} • Format: ${selectedCategory.ottFormat.label} (${selectedCategory.defaultDurationMinutes} min)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // M18: One-Click Character-to-Movie + Zero-Permission Photo Picker
            Text(
                text = "M18: Character-to-Movie (28 Steps + Zero-Permission Photo Picker)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            OutlinedTextField(
                value = titleInput,
                onValueChange = { titleInput = it },
                label = { Text("Production Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("m18_title_input")
            )
            OutlinedTextField(
                value = conceptInput,
                onValueChange = { conceptInput = it },
                label = { Text("Story Concept / Direction") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("m18_concept_input")
            )
            OutlinedTextField(
                value = characterNameInput,
                onValueChange = { characterNameInput = it },
                label = { Text("Lead Character Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("m18_char_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("m18_pick_character_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = "Pick Character Reference Photo",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedPhotoUri.isBlank()) "Pick Character Photo" else "Change Photo", maxLines = 1)
                }
                if (pickedPhotoUri.isNotBlank()) {
                    OutlinedButton(
                        onClick = { pickedPhotoUri = "" },
                        enabled = !isBusy,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("m18_clear_photo_button")
                    ) {
                        Text("Clear")
                    }
                }
            }
            Text(
                text = if (pickedPhotoUri.isBlank()) {
                    "Character Photo URI: None selected (original cast DNA used; tap Pick Character Photo to attach via Android Photo Picker)"
                } else {
                    "Selected Photo URI: $pickedPhotoUri"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("m18_selected_photo_label")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = consentConfirmed,
                    onCheckedChange = { consentConfirmed = it },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("m18_consent_checkbox")
                )
                Text(
                    text = "Likeness Consent Confirmed",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                Checkbox(
                    checked = rightsConfirmed,
                    onCheckedChange = { rightsConfirmed = it },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("m18_rights_checkbox")
                )
                Text(
                    text = "Rights Cleared",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    val photos = if (pickedPhotoUri.isNotBlank()) {
                        listOf(
                            CharacterReferencePhotoInput(
                                characterName = characterNameInput.ifBlank { "Lead Character" },
                                photoUri = pickedPhotoUri,
                                consentConfirmed = consentConfirmed,
                                rightsConfirmed = rightsConfirmed
                            )
                        )
                    } else {
                        emptyList()
                    }
                    onLaunchCharacterToMovie(
                        CharacterToMovieRequest(
                            title = titleInput,
                            storyConcept = conceptInput,
                            category = selectedCategory,
                            primaryLanguageCode = "hi",
                            targetDurationMinutes = selectedCategory.defaultDurationMinutes,
                            characterPhotos = photos,
                            performerAgeYears = 24,
                            estimatedCostInr = 0.0,
                            ownerApprovedPaidSpend = false
                        )
                    )
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("m18_launch_character_movie_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "Launch Character-to-Movie 28-Step Production", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Launch Character-to-Movie (28 Steps • QC-14 • ₹0.00)", maxLines = 1)
            }

            // M19: Daily 06:00 AM IST Serial & Micro Drama Factory
            OutlinedButton(
                onClick = onRunDaily0600AmSchedule,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("m19_run_daily_factory_button")
            ) {
                Icon(Icons.Default.Schedule, contentDescription = "Schedule 06:00 AM Daily Serial and Micro Drama Factory", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Generate 06:00 AM Daily Serial & Micro Drama Lineup", maxLines = 1)
            }

            // Live Telemetry Cards from Snapshot (M20, M21, M23, M26, M27, M28, M29, M30)
            if (snapshot != null) {
                if (snapshot.productionOrders.isNotEmpty()) {
                    Text(
                        text = "Active M17–M28 Production Orders (${snapshot.productionOrders.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    snapshot.productionOrders.take(3).forEach { order ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("m18_order_${order.orderId}")
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${order.title} [${order.contentCategoryCode}]",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(
                                            imageVector = if (order.finalReleaseLabelUnlocked) Icons.Default.VerifiedUser else Icons.Default.Lock,
                                            contentDescription = "Final Release Gate Status",
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (order.finalReleaseLabelUnlocked) "FINAL RELEASE" else "QC LOCKED (${order.qc14PassedCount}/14)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = "Division=${order.targetDivision} • Steps=${order.current28StepNumber}/28 • Status=${order.releaseStatus}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                val ottId = order.linkedOttContentId ?: order.orderId
                                OutlinedButton(
                                    onClick = { onPackageOttStreaming(ottId) },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("m23_package_ott_$ottId")
                                ) {
                                    Text("M23: Package HLS/DASH & Mint Playback Token ($ottId)", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // M21 + M25 + M26 + M29 Compact Truth Row
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("m21_26_29_truth_card")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Campaign, contentDescription = "Promo and Compliance Status", modifier = Modifier.size(16.dp))
                            Text(
                                text = "M21/M25 Promo Blueprints: ${snapshot.promoCampaigns.size} (14×6) • API Publish Confirmed: ${snapshot.promoCampaigns.count { it.apiPostConfirmed }}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Release Calendar & Resource Scheduler", modifier = Modifier.size(16.dp))
                            Text(
                                text = "M27 Calendar Milestones: ${snapshot.releaseCalendar.size} • M29 Resource Checks: ${snapshot.resourceAllocations.size} (${snapshot.resourceAllocations.firstOrNull()?.capacityVerdict ?: "N/A"})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(
                            text = "M26 Revenue Channels (${snapshot.revenueChannels.size}): ₹${String.format(Locale.US, "%.2f", snapshot.totalVerifiedRevenueInr)} Verified • Cost Tracked: ₹${String.format(Locale.US, "%.2f", snapshot.totalTrackedCostInr)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
