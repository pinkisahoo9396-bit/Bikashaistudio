package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun AdminDashboardScreen(viewModel: CinemaStudioViewModel) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshAdminTelemetryPhase12()
        viewModel.refreshMasterControlEcosystem()
    }

    val isAdmin = viewModel.authManager.isAdminUser()
    val currentUser by viewModel.currentUser.collectAsState()
    val creditAccount by viewModel.subscriptionCreditManager.creditAccount.collectAsState()
    val adminSummary by viewModel.adminTelemetrySummary.collectAsState()
    val providers by viewModel.unifiedProviders.collectAsState()
    val phase12Feedback by viewModel.phase12Feedback.collectAsState()

    var creditOverrideInput by remember(creditAccount.balance) { mutableStateOf("${creditAccount.balance}") }
    var overrideReason by remember { mutableStateOf("Production QA Audit Adjustment") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Text("ADMIN CONTROL PANEL", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Black)
            }
            TextButton(onClick = { viewModel.refreshAdminTelemetryPhase12() }) {
                Text("Refresh Live Data", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Surface(
            color = if (isAdmin) StudioSurfaceVariant else CrimsonRed.copy(alpha = 0.15f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, if (isAdmin) NeonEmerald else CrimsonRed),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.GppBad,
                    contentDescription = null,
                    tint = if (isAdmin) NeonEmerald else CrimsonRed,
                    modifier = Modifier.size(32.dp)
                )
                Column {
                    Text(
                        text = if (isAdmin) "STUDIO ADMINISTRATOR GATE (VERIFIED)" else "ACCESS RESTRICTED (RBAC)",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = if (isAdmin) {
                            "Authorized Admin: ${currentUser?.email ?: "Verified"}"
                        } else {
                            "Only designated studio admins have permission to access admin telemetry, error logs, or credit overrides."
                        },
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }

        if (!isAdmin) {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Role-Based Access Control (RBAC) Enforcement", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(
                        "Standard creator accounts cannot inspect system audit logs, alter credit balances, or bypass queue controls. Sign in with an authorized @bikashcinema.com administrator account to unlock.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            return
        }

        // Honest Real Telemetry Metrics (zero hardcoded numbers)
        val summary = adminSummary
        Text("LIVE ON-DEVICE & SYNCED TELEMETRY", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminMetricCard(
                title = "LOCAL PROJECTS",
                value = "${summary?.localProjectsCount ?: 0}",
                subtitle = "Synced to Firestore: ${summary?.syncedProjectsCount ?: 0}",
                accent = NeonEmerald,
                modifier = Modifier.weight(1f)
            )
            AdminMetricCard(
                title = "RUNNING JOBS",
                value = "${summary?.runningJobsCount ?: 0}",
                subtitle = "Completed: ${summary?.completedJobsCount ?: 0} • Failed: ${summary?.failedJobsCount ?: 0}",
                accent = CyberCyan,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminMetricCard(
                title = "PROVIDERS READY",
                value = "${summary?.providersReadyCount ?: 0}/${summary?.totalProvidersCount ?: 0}",
                subtitle = "Verified Readiness",
                accent = CinemaGold,
                modifier = Modifier.weight(1f)
            )
            val failRateStr = String.format(Locale.US, "%.1f%%", summary?.calculatedFailureRatePercent ?: 0.0)
            val usedMbStr = String.format(Locale.US, "%.2f MB", (summary?.storageUsedBytes ?: 0L) / (1024.0 * 1024.0))
            AdminMetricCard(
                title = "JOB FAIL RATE",
                value = failRateStr,
                subtitle = "Storage Used: $usedMbStr",
                accent = if ((summary?.failedJobsCount ?: 0) > 0) CrimsonRed else NeonEmerald,
                modifier = Modifier.weight(1f)
            )
        }

        if (summary != null) {
            Surface(
                color = StudioSurfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.5.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = summary.multiTenantBackendDisclosure,
                    color = TextSecondary,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Live Provider Status Matrix (directly from GlobalProviderJobAndAssetManager)
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("VERIFIED SERVICE & PROVIDER AVAILABILITY", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                if (providers.isEmpty()) {
                    Text("Evaluating providers...", color = TextMuted, fontSize = 11.sp)
                } else {
                    providers.forEach { p ->
                        val color = when {
                            p.isReadyToExecute -> NeonEmerald
                            p.verifiedStatus.contains("UNCONFIGURED") -> CinemaGold
                            else -> CrimsonRed
                        }
                        ProviderStatusRow(p.name, p.verifiedStatus, color)
                    }
                }
            }
        }

        // Recent System Error & Security Audit Logs
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("REAL ERROR & SECURITY AUDIT LOGS", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                val errors = summary?.recentAuditErrors.orEmpty()
                if (errors.isEmpty()) {
                    Text("No recorded RBAC denials, rate-limit blocks, or execution errors.", color = NeonEmerald, fontSize = 11.sp)
                } else {
                    errors.take(8).forEach { log ->
                        Text(
                            text = "[${log.outcome}] ${log.action}: ${log.sanitizedDetail}",
                            color = if (log.outcome == "ERROR") CrimsonRed else CinemaGold,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // Guarded Credit Override Tool
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ADMIN CREDIT OVERRIDE (RBAC GUARDED)", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Target Account: ${currentUser?.email ?: "Active User"}", color = TextPrimary, fontSize = 11.sp)
                Text("Current Active Balance: ${creditAccount.balance} credits", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = creditOverrideInput,
                    onValueChange = { creditOverrideInput = it },
                    label = { Text("New Exact Balance", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth().testTag("admin_credit_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaGold,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                OutlinedTextField(
                    value = overrideReason,
                    onValueChange = { overrideReason = it },
                    label = { Text("Audit Justification / Reason", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth().testTag("admin_reason_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaGold,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                if (phase12Feedback != null) {
                    Text(phase12Feedback!!, color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        val newBal = creditOverrideInput.toIntOrNull()
                        if (newBal != null && newBal >= 0) {
                            viewModel.adminAdjustCreditsGuarded(newBal, overrideReason)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("admin_apply_credits_btn")
                ) {
                    Text("Apply Administrative Adjustment", color = StudioBackground, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Text(value, color = accent, fontSize = 15.sp, fontWeight = FontWeight.Black)
            Text(subtitle, color = TextSecondary, fontSize = 8.sp)
        }
    }
}

@Composable
private fun ProviderStatusRow(name: String, status: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, color = TextPrimary, fontSize = 10.sp, modifier = Modifier.weight(1f))
        Surface(
            color = color.copy(alpha = 0.15f),
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(0.5.dp, color)
        ) {
            Text(
                status,
                color = color,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}
