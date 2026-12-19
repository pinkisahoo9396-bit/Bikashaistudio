package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.providers.GeminiDiagnosticCategory
import com.example.ai.providers.GeminiProbeDiagnosticReport
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.KineRed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioCardBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Diagnostic UI panel inside ProviderConfigurationScreen that captures and displays
 * pre-flight checks, root cause classification (Network vs. App Check vs. Firebase Auth/Config),
 * cause chain, and the exact scrollable error stack trace whenever Test Gemini fails.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeminiProbeDiagnosticCard(
    report: GeminiProbeDiagnosticReport,
    isTesting: Boolean,
    onRetry: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var stackTraceExpanded by remember(report.timestampEpochMs) {
        mutableStateOf(!report.succeeded)
    }
    var copiedNotice by remember(report.timestampEpochMs) { mutableStateOf(false) }

    val accentColor = when (report.category) {
        GeminiDiagnosticCategory.SUCCESS -> NeonEmerald
        GeminiDiagnosticCategory.NETWORK -> NeonAmber
        GeminiDiagnosticCategory.APP_CHECK -> KineRed
        GeminiDiagnosticCategory.FIREBASE_AUTH_CONFIG -> KineRed
        GeminiDiagnosticCategory.UNKNOWN -> KineRed
    }

    val categoryIcon = when (report.category) {
        GeminiDiagnosticCategory.SUCCESS -> Icons.Default.CheckCircle
        GeminiDiagnosticCategory.NETWORK -> Icons.Default.WifiOff
        GeminiDiagnosticCategory.APP_CHECK -> Icons.Default.Security
        else -> Icons.Default.BugReport
    }

    val formattedTime = remember(report.timestampEpochMs) {
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(report.timestampEpochMs))
    }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("gemini_diagnostic_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row with classification badge and close button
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
                        imageVector = categoryIcon,
                        contentDescription = report.category.label,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = if (report.succeeded) "GEMINI LIVE DIAGNOSTIC" else "GEMINI FAILURE DIAGNOSTIC",
                            color = accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "${report.modelName} • ${report.latencyMs}ms • $formattedTime",
                            color = TextMuted,
                            fontSize = 10.sp
                        )
                    }
                }

                IconButton(
                    onClick = onClear,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("clear_gemini_diagnostic_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss diagnostic report",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Failure Category Pill + Guidance
            Surface(
                color = accentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gemini_diagnostic_category_banner")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "ISOLATION CATEGORY: ${report.category.label}",
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = report.category.guidance,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }

            // Pre-flight Environment Telemetry Chips (Network, FirebaseApp, App Check, Auth)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gemini_diagnostic_env_checks")
            ) {
                DiagnosticStatusPill(
                    label = if (report.environment.isDeviceOnline) "Network: ONLINE" else "Network: OFFLINE",
                    isOk = report.environment.isDeviceOnline
                )
                DiagnosticStatusPill(
                    label = if (report.environment.firebaseInitialized) {
                        "FirebaseApp: OK (${report.environment.firebaseProjectId})"
                    } else {
                        "FirebaseApp: NOT INIT"
                    },
                    isOk = report.environment.firebaseInitialized
                )
                DiagnosticStatusPill(
                    label = "App Check: ${if (report.environment.appCheckProviderInstalled) report.environment.appCheckMode else "NOT INSTALLED"}",
                    isOk = report.environment.appCheckProviderInstalled
                )
                report.environment.appCheckDebugTokenInIntent?.let { hasToken ->
                    DiagnosticStatusPill(
                        label = "Debug Token Extra: ${if (hasToken) "PRESENT" else "MISSING"}",
                        isOk = hasToken
                    )
                }
                report.environment.appCheckDebugSecretStored?.let { hasSecret ->
                    DiagnosticStatusPill(
                        label = "Debug Secret Stored: ${if (hasSecret) "YES" else "NO"}",
                        isOk = hasSecret
                    )
                }
                if (report.environment.appCheckTokenStatus != "NOT_CHECKED") {
                    val tokenOk = report.environment.appCheckTokenStatus.startsWith("OK", ignoreCase = true)
                    DiagnosticStatusPill(
                        label = "App Check Token: ${report.environment.appCheckTokenStatus.take(72)}",
                        isOk = tokenOk
                    )
                }
                DiagnosticStatusPill(
                    label = "Google Auth: ${if (report.environment.firebaseUserSignedIn) "SIGNED IN" else "SIGNED OUT"}",
                    isOk = report.environment.firebaseUserSignedIn,
                    neutralWhenFalse = true
                )
            }

            if (!report.environment.appCheckInitError.isNullOrBlank()) {
                Text(
                    text = "App Check Init Error: ${report.environment.appCheckInitError}",
                    color = KineRed,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Summary / Response or Exception details
            if (report.succeeded && !report.responseSnippet.isNullOrBlank()) {
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Live Reply: \"${report.responseSnippet}\"",
                        color = NeonEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (!report.succeeded) {
                Surface(
                    color = StudioBackground,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, KineRed.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gemini_diagnostic_exception_summary")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = report.exceptionClass ?: "Exception",
                            color = CinemaGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        SelectionContainer {
                            Text(
                                text = report.errorMessage ?: report.summaryMessage,
                                color = TextPrimary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        if (report.rootCauseChain.size > 1) {
                            HorizontalDivider(
                                color = StudioCardBorder,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            Text(
                                text = "CAUSE CHAIN",
                                color = TextMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            report.rootCauseChain.forEachIndexed { index, causeLine ->
                                Text(
                                    text = "${index + 1}. $causeLine",
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }

            // Expandable Exact Stack Trace Viewer
            if (!report.fullStackTrace.isNullOrBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "EXACT ERROR STACK TRACE",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        TextButton(
                            onClick = { stackTraceExpanded = !stackTraceExpanded },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("toggle_gemini_stack_trace_button")
                        ) {
                            Icon(
                                imageVector = if (stackTraceExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (stackTraceExpanded) "Collapse stack trace" else "Expand stack trace",
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (stackTraceExpanded) "Hide Trace" else "Show Trace",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    AnimatedVisibility(visible = stackTraceExpanded) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 100.dp, max = 260.dp)
                                .background(ObsidianBlack, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .testTag("gemini_diagnostic_stack_trace_box")
                        ) {
                            SelectionContainer {
                                Text(
                                    text = report.fullStackTrace.orEmpty(),
                                    color = Color(0xFFFFB4AB),
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }

            // Actions: Copy Full Report + Retry Test
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(report.toShareableReport()))
                        copiedNotice = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.16f)),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("copy_gemini_diagnostic_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (copiedNotice) "Copied Report!" else "Copy Stack Trace",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onRetry,
                    enabled = !isTesting,
                    border = BorderStroke(1.dp, CinemaGold),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("retry_gemini_diagnostic_button")
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            color = CinemaGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = CinemaGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isTesting) "Testing..." else "Retry",
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagnosticStatusPill(
    label: String,
    isOk: Boolean,
    neutralWhenFalse: Boolean = false
) {
    val pillColor = when {
        isOk -> NeonEmerald
        neutralWhenFalse -> NeonCyan
        else -> KineRed
    }
    Surface(
        color = pillColor.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.5.dp, pillColor.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            color = pillColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}
