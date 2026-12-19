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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.Phase39CharacterContinuityEntity
import com.example.data.local.Phase39SceneQcReviewEntity
import com.example.data.local.Phase39StudioDepartmentEntity
import com.example.studio39.CinemaDivision

@Composable
fun Phase39DepartmentsTab(
    departments: List<Phase39StudioDepartmentEntity>,
    selectedDivision: String,
    onSelectDivision: (String) -> Unit,
    onOpenRoute: (String) -> Unit
) {
    val filtered = if (selectedDivision == "ALL") departments else departments.filter { it.divisionCode == selectedDivision }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 980.dp)
            .testTag("studio39_departments_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "8 Complete Cinema Divisions (${departments.size} Specialist AI Roles)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Creative, Visual, Cinematography, Character DNA, Video, Audio, Post-Production, and Production Ops coordinated by BIKASH AI CEO.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedDivision == "ALL",
                                onClick = { onSelectDivision("ALL") },
                                label = { Text("All (${departments.size})") },
                                modifier = Modifier.testTag("studio39_div_ALL")
                            )
                        }
                        items(CinemaDivision.entries) { div ->
                            FilterChip(
                                selected = selectedDivision == div.code,
                                onClick = { onSelectDivision(div.code) },
                                label = { Text(div.displayName) },
                                modifier = Modifier.testTag("studio39_div_${div.code}")
                            )
                        }
                    }
                }
            }
        }

        items(filtered, key = { it.roleId }) { role ->
            Card(
                onClick = { onOpenRoute(role.linkedStudioRouteKey) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "${role.roleTitle} • ${role.divisionName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = role.responsibilitySummary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Status: ${role.status} • Specialization: ${role.styleSpecialization} • Quality: ${role.qualityScorePercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun Phase39CharacterAndQcTab(
    characters: List<Phase39CharacterContinuityEntity>,
    sceneQcs: List<Phase39SceneQcReviewEntity>,
    onAuditCharacter: (String, String?) -> Unit,
    onRunQcPass: (String) -> Unit,
    onApproveScene: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 980.dp)
            .testTag("studio39_dna_qc_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Character Consistency Engine & 8-Point Automatic Quality Control",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tracks all 9 Character DNA attributes (Face Refs, Facial Features, Hairstyle, Clothing, Body, Voice, Personality, Age, Relationships). Scenes can NEVER be approved without running an actual 8-point QC check.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (characters.isEmpty() && sceneQcs.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Text(
                        text = "Launch a One-Click Full Movie Production first to generate 9-attribute Character DNA records and 8-point Scene QC gates.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        if (sceneQcs.isNotEmpty()) {
            item {
                Text(
                    text = "Production Quality Center (${sceneQcs.size} Scenes)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(sceneQcs, key = { it.qcReviewId }) { qc ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${qc.sceneTitle} [${qc.approvalStatus}]",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "QC Executed: ${qc.qcExecuted} • Score: ${qc.qcScorePercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Checks: Char=${qc.characterConsistencyPassed} | Visual=${qc.visualDefectsPassed} | Continuity=${qc.sceneContinuityPassed} | Audio=${qc.audioQualityPassed} | Sync=${qc.dialogueSyncPassed} | Light=${qc.lightingConsistencyPassed} | Render=${qc.renderingDefectsPassed} | Story=${qc.storyContinuityPassed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(text = qc.revisionProposal, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onRunQcPass(qc.qcReviewId) },
                                modifier = Modifier.testTag("studio39_run_qc_${qc.qcReviewId}")
                            ) {
                                Text("Run 8-Point QC")
                            }
                            OutlinedButton(
                                onClick = { onApproveScene(qc.qcReviewId) },
                                modifier = Modifier.testTag("studio39_approve_scene_${qc.qcReviewId}")
                            ) {
                                Text("Approve Scene")
                            }
                        }
                    }
                }
            }
        }

        if (characters.isNotEmpty()) {
            item {
                Text(
                    text = "9-Attribute Character DNA Consistency (${characters.size} Characters)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(characters, key = { it.characterRecordId }) { c ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${c.characterName} (${c.roleArchetype}) • Locked=${c.isIdentityLocked}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(text = "Face Ref: ${c.faceReferencesSummary} | Conditioning Ready: ${c.referenceConditioningSupported}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(text = "Features: ${c.facialFeatures} | Hair: ${c.hairstyle}", style = MaterialTheme.typography.bodySmall)
                        Text(text = "Clothing: ${c.clothingSpec} | Body: ${c.bodyProportions}", style = MaterialTheme.typography.bodySmall)
                        Text(text = "Voice: ${c.voiceIdentity} | Age: ${c.ageAppearance}", style = MaterialTheme.typography.bodySmall)
                        Text(text = "Personality: ${c.personalityTraits} | Relationships: ${c.characterRelationships}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Continuity Audit (${c.continuityErrorsCount} issues): ${c.continuityReportNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (c.continuityErrorsCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                        )
                        OutlinedButton(
                            onClick = { onAuditCharacter(c.characterRecordId, "Verified Portrait Pack (Front + Profile + 3/4)") },
                            modifier = Modifier.testTag("studio39_audit_char_${c.characterRecordId}")
                        ) {
                            Text("Verify DNA & Resolve Continuity")
                        }
                    }
                }
            }
        }
    }
}
