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
import com.example.data.local.Phase38EthicalSecurityFindingEntity
import com.example.data.local.Phase38OpenModelEntity
import com.example.mayavi38.OpenModelCategory

@Composable
fun Mayavi38EthicalSecurityTab(
    findings: List<Phase38EthicalSecurityFindingEntity>,
    lastInspectionNote: String?,
    onRunFullAudit: () -> Unit,
    onInspectPayload: (String) -> Unit
) {
    var payloadInput by rememberSaveable { mutableStateOf("https://huggingface.co/docs/diffusers") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 960.dp)
            .testTag("mayavi38_security_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Mayavi Ethical Security Center (Authorized Local Environment Only)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Defensively audits app security, dependencies, HTTPS/SSRF boundaries, Firestore rules, secret leakage, and Android permissions. Strictly blocks credential theft and unauthorized attacks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = payloadInput,
                        onValueChange = { payloadInput = it },
                        label = { Text("Inspect URL / Config / Prompt for Secrets & SSRF") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mayavi38_security_payload_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onInspectPayload(payloadInput) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mayavi38_inspect_payload_button")
                        ) {
                            Text("Inspect Payload")
                        }
                        OutlinedButton(
                            onClick = onRunFullAudit,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mayavi38_run_security_audit_button")
                        ) {
                            Text("Run 8-Point Audit")
                        }
                    }
                    if (!lastInspectionNote.isNullOrBlank()) {
                        Text(
                            text = lastInspectionNote,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("mayavi38_last_inspection_note")
                        )
                    }
                }
            }
        }

        items(findings, key = { it.findingId }) { f ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "${f.title} [${f.severity} • ${f.status}]",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Scope: ${f.targetScope}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(text = f.technicalDetail, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "Recommendation: ${f.secureCodingRecommendation}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun Mayavi38OpenModelsTab(
    openModels: List<Phase38OpenModelEntity>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit
) {
    val filtered = if (selectedCategory == "ALL") openModels else openModels.filter { it.categoryCode == selectedCategory }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 960.dp)
            .testTag("mayavi38_open_models_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Global Open Model Discovery Center (${openModels.size} Verified Entries)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Evaluates legally available open-weight Video, Image, Music, Speech, Language, Animation, and VFX ecosystems with commercial license and GPU requirements.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == "ALL",
                                onClick = { onSelectCategory("ALL") },
                                label = { Text("All (${openModels.size})") },
                                modifier = Modifier.testTag("mayavi38_filter_ALL")
                            )
                        }
                        items(OpenModelCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat.code,
                                onClick = { onSelectCategory(cat.code) },
                                label = { Text(cat.displayName) },
                                modifier = Modifier.testTag("mayavi38_filter_${cat.code}")
                            )
                        }
                    }
                }
            }
        }

        items(filtered, key = { it.modelId }) { m ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "${m.modelName} (${m.maintainerOrg})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "License: ${m.licenseName} [${m.commercialLicenseStatus}] • Min VRAM: ${m.minGpuVramGb}GB",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Feasibility: ${m.deploymentFeasibility} • Cost Tier: ${m.estimatedInferenceCostTier}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(text = m.cinemaUseCaseSummary, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "License Note: ${m.licenseRestrictionNote} • ${m.officialRepoUrl}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
