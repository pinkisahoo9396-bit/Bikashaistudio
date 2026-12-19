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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tier3.setup.LiveGpuInferenceVerificationResult
import com.example.tier3.setup.OwnerSetupAssistantSnapshot
import java.util.Locale

/**
 * TIER 3.1.1 — AUTONOMOUS OWNER SETUP ASSISTANT PANEL (Integrated inside existing Supreme AI CEO).
 * Provides:
 * - Zero-secret-in-chat security shield & ₹0.00 budget protection banner
 * - One-tap Safe Auto-Preparation (256-bit local EncryptedSharedPreferences token + audit)
 * - Live Free GPU Worker Health & Per-Model Availability probe (FLUX / LTX / Wan 2.1 / Kokoro / MuseTalk)
 * - Real GPU Inference Verification (only marks LIVE_VERIFIED on SHA-256 validated binary)
 * - Android Cloud Device Lab card strictly separating KVM Emulator vs Physical Device results
 * - Simple Hindi Step-by-Step Owner Instructions
 */
@Composable
fun Ceo42OwnerSetup311Panel(
    snapshot: OwnerSetupAssistantSnapshot?,
    lastInferenceResult: LiveGpuInferenceVerificationResult?,
    isBusy: Boolean,
    onAutoPrepareSafeSetup: () -> Unit,
    onProbeFreeGpuWorker: () -> Unit,
    onVerifyRealInference: () -> Unit,
    onOpenTier2GpuConfig: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("setup311_assistant_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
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
                        imageVector = Icons.Default.Build,
                        contentDescription = "Autonomous Owner Setup Assistant",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "TIER 3.1.1 • Autonomous Owner Setup Assistant",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "₹0.00 SAFE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Security Guarantee: Never ask Owner for passwords / keys / tokens in chat
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup311_no_secrets_in_chat_banner")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Secrets Protection Policy",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "सुरक्षा लॉक: कभी भी पासवर्ड, OTP, प्राइवेट की या टोकन चैट में न डालें। सभी टोकन केवल सुरक्षित ऐप वॉल्ट / Hugging Face Space Secrets में रहते हैं।",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            // Primary Action Controls (48dp minimum touch targets)
            Button(
                onClick = onAutoPrepareSafeSetup,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("setup311_auto_prepare_button")
            ) {
                Icon(Icons.Default.CloudDone, contentDescription = "Auto Prepare Safe Setup", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Auto-Prepare Safe Setup (Vault Token + Audit • ₹0.00)")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onProbeFreeGpuWorker,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("setup311_probe_gpu_button")
                ) {
                    Icon(Icons.Default.Memory, contentDescription = "Probe Free GPU Worker", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Probe GPU", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onVerifyRealInference,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("setup311_verify_inference_button")
                ) {
                    Icon(Icons.Default.Science, contentDescription = "Verify Real GPU Inference", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Verify Live GPU", maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = onOpenTier2GpuConfig,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("setup311_open_tier2_config_button")
            ) {
                Text("Open Tier 2 HTTPS URL & Encrypted Vault Settings")
            }

            lastInferenceResult?.let { inf ->
                Surface(
                    color = if (inf.verified) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup311_last_inference_result")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Real GPU Inference Check (${inf.modelId}): ${inf.honestStatus.label} • Cost ₹${String.format(Locale.US, "%.2f", inf.actualCostInr)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = inf.messageHindi, style = MaterialTheme.typography.bodySmall)
                        Text(text = inf.messageEnglish, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (snapshot != null) {
                // Simple Hindi Step-by-Step Guide
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup311_hindi_guide_section")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "मालिक के लिए सरल हिंदी सेटअप गाइड (${snapshot.configuredChecklistCount}/${snapshot.setupChecklist.size} तैयार • ${snapshot.liveVerifiedChecklistCount}/${snapshot.setupChecklist.size} लाइव)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        snapshot.simpleHindiStepByStepGuide.forEach { line ->
                            Text(text = "• $line", style = MaterialTheme.typography.bodySmall)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .testTag("setup311_probe_command_hint")
                        ) {
                            Text(
                                text = "Live Probe कमांड: TIER2_WORKER_URL=\"https://<space>.hf.space\" TIER2_WORKER_AUTH_TOKENS=\"<vault-token>\" python3 tier2-cloud-worker/deploy/live_gpu_acceptance_probe.py",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }

                // Final Verification Report & Budget Guard (Step 8)
                val reportStatusLabel = when {
                    snapshot.liveGpuInferenceVerified -> "LIVE_VERIFIED"
                    snapshot.workerEndpointConfigured && snapshot.workerHealthReachable && !snapshot.workerGpuDetected -> "BLOCKED"
                    else -> "OWNER_SETUP_REQUIRED"
                }
                Surface(
                    color = if (snapshot.liveGpuInferenceVerified) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup311_final_verification_report")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Final Verification Report [$reportStatusLabel] • Compute Cost: ₹${String.format(Locale.US, "%.2f", snapshot.actualCostInr)} / ₹${String.format(Locale.US, "%.2f", snapshot.budgetCapInr)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Endpoint: ${if (snapshot.workerEndpointConfigured) "CONFIGURED (HTTPS)" else "OWNER_SETUP_REQUIRED"} • Vault Token: ${if (snapshot.bearerTokenStoredInVault) "STORED" else "NOT_SET"} • Paid Billing: BLOCKED",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = "GPU: ${snapshot.workerGpuName} (${snapshot.workerVramFreeMb} MB Free) • Emulator Verified: ${snapshot.emulatorVerificationPassed} • Physical Device Verified: ${snapshot.physicalDeviceVerificationPassed}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        lastInferenceResult?.let { inf ->
                            Text(
                                text = "Artifact Proof: ${inf.outputMimeType ?: "NONE"} • ${inf.outputSizeBytes} B • SHA-256: ${inf.outputSha256?.take(16) ?: "PENDING"}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                // Free GPU Options & Honest Eligibility (No-Card vs Card Warning)
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("setup311_free_gpu_options_section")
                ) {
                    Text(
                        text = "Free Cloud GPU Services (${snapshot.freeGpuOptions.size} Audited • Live GPU=${snapshot.liveGpuInferenceVerified})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    snapshot.freeGpuOptions.forEach { opt ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (opt.recommendedForZeroRupee) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup311_gpu_opt_${opt.id}")
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${opt.name} [${opt.eligibilityTier.label}]",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Card Required: ${if (opt.requiresCreditCard) "YES (Do NOT auto-enable)" else "NO"} • Permanent HTTPS: ${if (opt.permanentHttpsSupported) "YES" else "NO (Batch Only)"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (opt.requiresCreditCard) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                                Text(text = opt.freeQuotaSummary, style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = "Prepared File: ${opt.preparedDeploymentFile}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Model-Specific Availability Matrix
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup311_model_availability_section")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Model-Specific Availability (${snapshot.modelAvailability.size} Models • Worker GPU=${snapshot.workerGpuName})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        snapshot.modelAvailability.forEach { m ->
                            Text(
                                text = "• ${m.displayName} [${m.honestStatus.label}] (${m.minVramMb}MB VRAM${if (m.consentRequired) ", Consent Gate" else ""}): ${m.detailHindi}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                // Android Cloud Device Lab: Strict Emulator vs Physical Device Separation
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup311_android_cloud_lab_section")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = "Android Cloud Device Lab",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Android Cloud Lab (Emulator=${snapshot.emulatorVerificationPassed} | Physical Device=${snapshot.physicalDeviceVerificationPassed})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        snapshot.androidCloudLabTracks.forEach { track ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${track.environmentType} • ${track.title} [${track.currentStatus.label}]",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Workflow: ${track.workflowFile} • Secret: ${track.secretRequired}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = track.hindiActionStep,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
