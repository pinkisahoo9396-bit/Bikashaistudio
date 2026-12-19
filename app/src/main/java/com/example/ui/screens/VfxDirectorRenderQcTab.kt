package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.vfx18.VfxControlRoomSnapshot
import org.json.JSONArray

@Composable
fun VfxDirectorRenderQcTab(
    snapshot: VfxControlRoomSnapshot,
    callbacks: VfxControlRoomCallbacks
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .testTag("vfx_tab3_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AI SCENE-AWARE VFX DIRECTOR", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            Text("Inspects Screenplay, Storyboard, Character DNA, World Building & Continuity", color = TextSecondary, fontSize = 10.sp)
                        }
                        Button(
                            onClick = { callbacks.onAnalyzeSceneVfx(snapshot.selectedSceneNumber) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("vfx_analyze_scene_btn")
                        ) {
                            Text("Analyze Scene", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    snapshot.sceneRecommendations.forEach { rec ->
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().testTag("vfx_rec_card_${rec.recId}")
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(rec.recommendedEffectName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = rec.status,
                                        color = when (rec.status) {
                                            "APPROVED" -> NeonEmerald
                                            "MODIFIED" -> CyberCyan
                                            "REJECTED" -> AdyaElectricRed
                                            else -> CinemaGold
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Text(rec.rationale, color = TextSecondary, fontSize = 10.sp)
                                Text("${rec.continuityNotes} • Dir: ${rec.effectDirection}", color = CyberCyan, fontSize = 9.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { callbacks.onRespondRecommendation(rec.recId, "APPROVED", "") },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = StudioBackground),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vfx_rec_approve_${rec.recId}")
                                    ) {
                                        Text("Approve", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { callbacks.onRespondRecommendation(rec.recId, "MODIFIED", "Adjusted subtle bloom") },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vfx_rec_modify_${rec.recId}")
                                    ) {
                                        Text("Modify", fontSize = 10.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { callbacks.onRespondRecommendation(rec.recId, "REJECTED", "") },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vfx_rec_reject_${rec.recId}")
                                    ) {
                                        Text("Reject", fontSize = 10.sp, color = AdyaElectricRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        snapshot.consistencyAudit?.let { audit ->
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("vfx_consistency_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("CHARACTER & ENVIRONMENT CONTINUITY GUARD", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        Text("Approved Character Refs Locked & Untouched: ${audit.approvedRefsLockedCount}", color = TextPrimary, fontSize = 11.sp)
                        Text("Costume: ${audit.costumeSummary}", color = TextSecondary, fontSize = 10.sp)
                        Text("Environment: ${audit.environmentAnchor}", color = TextSecondary, fontSize = 10.sp)
                        Text("Lighting: ${audit.lightingTone} • Direction: ${audit.effectDirection} • Palette: ${audit.paletteHex}", color = CyberCyan, fontSize = 10.sp)
                        audit.warnings.forEach { w ->
                            Text("Warning: $w", color = AdyaNeonOrange, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("VFX RENDER MANAGER (ACTUAL SUPPORTED CAPABILITIES)", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    snapshot.supportedRenderCapabilities.forEach { cap ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${cap.label} (${cap.resolution} @ ${cap.fps}fps)", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(cap.notes, color = if (cap.isLocallySupported) NeonEmerald else AdyaNeonOrange, fontSize = 10.sp)
                            }
                            Button(
                                onClick = {
                                    val pidProvider = if (cap.format == "CLOUD_RENDER") "cloud-render-farm" else "local-android-compositor"
                                    callbacks.onEnqueueRender(snapshot.selectedSceneNumber, pidProvider, cap)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (cap.isLocallySupported) CinemaGold else StudioSurfaceVariant,
                                    contentColor = if (cap.isLocallySupported) StudioBackground else TextPrimary
                                ),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("vfx_render_btn_${cap.id}")
                            ) {
                                Text(if (cap.isLocallySupported) "Render" else "Try Cloud", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        items(snapshot.renderJobs, key = { it.jobId }) { job ->
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth().testTag("vfx_render_job_${job.jobId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(job.jobTitle, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${job.status} (${job.progressPercent}%)",
                            color = when (job.status) {
                                "COMPLETED" -> NeonEmerald
                                "FAILED" -> AdyaElectricRed
                                "CANCELLED" -> AdyaNeonOrange
                                else -> CyberCyan
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text("${job.providerId} • ${job.targetResolution} ${job.outputFormat}", color = TextSecondary, fontSize = 10.sp)
                    if (job.errorMessage.isNotBlank()) {
                        Text(job.errorMessage, color = AdyaNeonOrange, fontSize = 10.sp)
                    }
                    if (job.outputFilePath.isNotBlank()) {
                        Text("Output: ${job.outputFilePath.substringAfterLast('/')} (${job.fileSizeBytes} bytes)", color = NeonEmerald, fontSize = 10.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (job.status == "QUEUED" || job.status == "PROCESSING") {
                            OutlinedButton(
                                onClick = { callbacks.onCancelRender(job.jobId) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("vfx_cancel_${job.jobId}")
                            ) {
                                Text("Cancel", fontSize = 10.sp, color = AdyaElectricRed)
                            }
                        }
                        if (job.status == "FAILED" || job.status == "CANCELLED") {
                            OutlinedButton(
                                onClick = { callbacks.onRetryRender(job.jobId, true) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("vfx_retry_${job.jobId}")
                            ) {
                                Text("Retry Local PNG", fontSize = 10.sp, color = CyberCyan)
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("VFX PROVIDER INTEGRATIONS", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    snapshot.providers.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.displayName} [${p.status}]", color = if (p.status == "CONNECTED") NeonEmerald else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text(p.lastTestResult, color = TextSecondary, fontSize = 9.sp)
                            }
                            OutlinedButton(
                                onClick = { callbacks.onTestProvider(p.providerId) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("vfx_test_provider_${p.providerId}")
                            ) {
                                Text("Test", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth().testTag("vfx_qc_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("VFX QUALITY CONTROL AUDIT", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    val report = snapshot.latestQcReport
                    if (report == null) {
                        Text("Tap Run QC in top bar to inspect missing FX, flicker, visible boundaries, color mismatch & AV sync.", color = TextSecondary, fontSize = 10.sp)
                    } else {
                        Text(report.summary, color = if (report.overallStatus == "READY") NeonEmerald else AdyaNeonOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        val arr = runCatching { JSONArray(report.checksJson) }.getOrNull()
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                val passed = obj.optBoolean("passed", false)
                                Text(
                                    text = "${if (passed) "PASS" else "WARN"} • ${obj.optString("title")}: ${obj.optString("detail")}",
                                    color = if (passed) NeonEmerald else AdyaNeonOrange,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
