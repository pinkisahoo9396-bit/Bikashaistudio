package com.example.ui.components

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.FileObserver
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.automirrored.filled.Article

private sealed interface CoverageDashboardUiState {
    data object Loading : CoverageDashboardUiState
    data class Loaded(
        val badge: ParsedCoverageBadge?,
        val badgeError: String?,
        val reportTarget: LocalJacocoReportTarget
    ) : CoverageDashboardUiState
}

/**
 * CoverageDashboard
 *
 * Fetches and renders the dynamically generated `cinema-engine-coverage.svg` badge, displays
 * live JaCoCo summary metrics extracted from the local report when available, and provides
 * a prominent "View Full Report" action that opens the locally generated JaCoCo HTML index file
 * (`app/build/reports/jacoco/jacocoCinemaEngineReport/html/index.html`) inside an interactive
 * full-screen WebView or external browser via FileProvider.
 */
@Composable
fun CoverageDashboard(
    modifier: Modifier = Modifier,
    onOpenDiagnostics: (() -> Unit)? = null,
    onOpenTelemetry: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var reloadTrigger by remember { mutableIntStateOf(0) }
    var uiState by remember { mutableStateOf<CoverageDashboardUiState>(CoverageDashboardUiState.Loading) }
    var showFullReportDialog by remember { mutableStateOf(false) }

    // Live observer for runtime badge/report updates under filesDir/docs/badges
    DisposableEffect(context) {
        val watchDir = File(context.filesDir, "docs/badges")
        val observer: FileObserver? = if (watchDir.exists() && watchDir.isDirectory) {
            val mask = FileObserver.CLOSE_WRITE or FileObserver.MOVED_TO or FileObserver.CREATE or FileObserver.MODIFY
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                object : FileObserver(watchDir, mask) {
                    override fun onEvent(event: Int, path: String?) {
                        if (path == null || path.endsWith("cinema-engine-coverage.svg")) {
                            reloadTrigger++
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                object : FileObserver(watchDir.absolutePath, mask) {
                    override fun onEvent(event: Int, path: String?) {
                        if (path == null || path.endsWith("cinema-engine-coverage.svg")) {
                            reloadTrigger++
                        }
                    }
                }
            }.also { it.startWatching() }
        } else {
            null
        }
        onDispose { observer?.stopWatching() }
    }

    LaunchedEffect(reloadTrigger) {
        uiState = CoverageDashboardUiState.Loading
        val (badgeResult, reportTarget) = withContext(Dispatchers.IO) {
            CoverageBadgeRepository.loadCoverageBadge(context) to
                CoverageBadgeRepository.resolveJacocoHtmlReport(context)
        }
        uiState = CoverageDashboardUiState.Loaded(
            badge = badgeResult.getOrNull(),
            badgeError = badgeResult.exceptionOrNull()?.message,
            reportTarget = reportTarget
        )
    }

    val loadedState = uiState as? CoverageDashboardUiState.Loaded
    val accentColor = when {
        loadedState?.badge != null ->
            CoverageBadgeSvgParser.parseHexColor(loadedState.badge.rightFillHex, NeonEmerald)
        loadedState?.badgeError != null -> AdyaElectricRed
        else -> CyberCyan
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("coverage_dashboard_root")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Assessment,
                                contentDescription = "Coverage Dashboard",
                                tint = accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "COVERAGE DASHBOARD",
                            color = NeonGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "JaCoCo CinemaEngine Quality & HTML Report",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { reloadTrigger++ },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("coverage_dashboard_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Coverage Dashboard",
                        tint = CyberCyan
                    )
                }
            }

            when (val state = uiState) {
                CoverageDashboardUiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioSurfaceVariant)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = CyberCyan
                        )
                        Text(
                            text = "Fetching cinema-engine-coverage.svg and JaCoCo report...",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                is CoverageDashboardUiState.Loaded -> {
                    val badge = state.badge
                    val reportTarget = state.reportTarget

                    // Badge Display Section
                    if (badge != null) {
                        Surface(
                            color = ObsidianCore,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StudioCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "cinema-engine-coverage.svg",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Surface(
                                        color = accentColor.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(0.5.dp, accentColor.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = "${badge.qualityTier.label} • ${badge.valueText}",
                                            color = accentColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                DynamicSvgCoverageBadge(
                                    badge = badge,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                val progress = ((badge.coveragePercent ?: 0f) / 100f).coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = accentColor,
                                    trackColor = StudioSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )

                                Text(
                                    text = "${badge.qualityTier.guidance} • Source: ${badge.sourceType.displayLabel}",
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = AdyaElectricRed.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AdyaElectricRed.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = "SVG Badge Missing",
                                    tint = AdyaElectricRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = state.badgeError ?: "Unable to fetch cinema-engine-coverage.svg",
                                    color = TextPrimary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    // Parsed JaCoCo index.html counter metrics (when local report exists)
                    reportTarget.summary?.let { summary ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            summary.lines?.let { lines ->
                                CoverageMetricTile(
                                    label = "LINES",
                                    primary = "${lines.covered}/${lines.total}",
                                    secondary = String.format(Locale.US, "%.1f%%", lines.percent),
                                    accent = accentColor,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            summary.methods?.let { methods ->
                                CoverageMetricTile(
                                    label = "METHODS",
                                    primary = "${methods.covered}/${methods.total}",
                                    secondary = String.format(Locale.US, "%.1f%%", methods.percent),
                                    accent = CyberCyan,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            summary.classes?.let { classes ->
                                CoverageMetricTile(
                                    label = "CLASSES",
                                    primary = "${classes.covered}/${classes.total}",
                                    secondary = String.format(Locale.US, "%.1f%%", classes.percent),
                                    accent = NeonGold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Local JaCoCo HTML Index File Reference Banner
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            0.5.dp,
                            if (reportTarget.isAvailable) NeonEmerald.copy(alpha = 0.5f) else NeonAmber.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "LOCAL JACOCO HTML INDEX",
                                    color = TextMuted,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.6.sp
                                )
                                Text(
                                    text = if (reportTarget.isAvailable) "READY" else "GENERATE VIA GRADLE",
                                    color = if (reportTarget.isAvailable) NeonEmerald else NeonAmber,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Text(
                                text = reportTarget.displayPath,
                                color = TextPrimary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val updatedText = remember(reportTarget.lastUpdatedEpochMs) {
                                reportTarget.lastUpdatedEpochMs?.let { ts ->
                                    SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date(ts))
                                }
                            }
                            Text(
                                text = buildString {
                                    append(reportTarget.sourceLabel)
                                    if (updatedText != null) append(" • Synced $updatedText")
                                },
                                color = TextSecondary,
                                fontSize = 9.sp
                            )
                        }
                    }

                    // Primary Action: View Full Report Button
                    Button(
                        onClick = { showFullReportDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonGold,
                            contentColor = StudioBackground
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("coverage_dashboard_view_full_report_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Article,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "View Full Report",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    // Optional secondary quick navigation
                    if (onOpenDiagnostics != null || onOpenTelemetry != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onOpenDiagnostics != null) {
                                OutlinedButton(
                                    onClick = onOpenDiagnostics,
                                    border = BorderStroke(1.dp, StudioCardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("coverage_dashboard_diagnostics_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Analytics,
                                        contentDescription = null,
                                        tint = NeonGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Engine Audit", color = TextPrimary, fontSize = 11.sp)
                                }
                            }
                            if (onOpenTelemetry != null) {
                                OutlinedButton(
                                    onClick = onOpenTelemetry,
                                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("coverage_dashboard_telemetry_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MonitorHeart,
                                        contentDescription = null,
                                        tint = CyberCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Telemetry", color = CyberCyan, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    if (showFullReportDialog) {
                        JacocoFullReportDialog(
                            reportTarget = reportTarget,
                            onDismiss = { showFullReportDialog = false },
                            onRefresh = { reloadTrigger++ }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverageMetricTile(
    label: String,
    primary: String,
    secondary: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, StudioCardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = TextMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = secondary,
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = primary,
                color = TextSecondary,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun JacocoFullReportDialog(
    reportTarget: LocalJacocoReportTarget,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var currentPageTitle by remember { mutableStateOf("JaCoCo HTML Report") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("jacoco_full_report_dialog"),
            containerColor = StudioBackground,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBlack),
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("jacoco_report_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close JaCoCo Report",
                                tint = TextPrimary
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = currentPageTitle,
                                color = NeonGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = reportTarget.displayPath.substringAfterLast("reports/"),
                                color = TextSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        if (reportTarget.isAvailable) {
                            IconButton(
                                onClick = { webViewRef?.goBack() },
                                enabled = canGoBack,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("jacoco_report_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Previous Report Page",
                                    tint = if (canGoBack) TextPrimary else TextMuted
                                )
                            }
                            IconButton(
                                onClick = { webViewRef?.goForward() },
                                enabled = canGoForward,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("jacoco_report_forward_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Next Report Page",
                                    tint = if (canGoForward) TextPrimary else TextMuted
                                )
                            }
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        val exportedFile = withContext(Dispatchers.IO) {
                                            CoverageBadgeRepository.exportReportForExternalViewer(
                                                context = context,
                                                target = reportTarget
                                            )
                                        }
                                        if (exportedFile != null) {
                                            openHtmlReportExternally(context, exportedFile)
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Unable to prepare local HTML report file.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("jacoco_report_open_external_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open JaCoCo HTML Externally",
                                    tint = CyberCyan
                                )
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val reportUrl = reportTarget.webViewUrl
                if (reportTarget.isAvailable && reportUrl != null) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("jacoco_report_webview"),
                        factory = { ctx ->
                            val allowedBaseUrl = reportUrl.substringBeforeLast("/") + "/"
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.allowFileAccess = true
                                settings.allowContentAccess = false
                                @Suppress("DEPRECATION")
                                settings.allowFileAccessFromFileURLs = false
                                @Suppress("DEPRECATION")
                                settings.allowUniversalAccessFromFileURLs = false
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val reqUrl = request?.url ?: return true
                                        val scheme = reqUrl.scheme?.lowercase(Locale.US)
                                        if (scheme != "file") return true
                                        val normalized = runCatching {
                                            java.net.URI(reqUrl.toString()).normalize().toString()
                                        }.getOrNull() ?: return true
                                        // Allow navigation strictly within the local JaCoCo report directory
                                        return !normalized.startsWith(allowedBaseUrl)
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                        val title = view?.title?.takeIf { it.isNotBlank() }
                                        if (title != null) currentPageTitle = title
                                    }
                                }
                                loadUrl(reportUrl)
                                webViewRef = this
                            }
                        },
                        update = { view ->
                            if (view.url.isNullOrBlank()) {
                                view.loadUrl(reportUrl)
                            }
                        }
                    )
                } else {
                    // Honest guidance when the JaCoCo HTML report has not yet been generated on the build host
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = "JaCoCo Report Not Yet Generated",
                            tint = NeonAmber,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Local JaCoCo HTML Report Not Yet Generated",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Expected local index file:\n${reportTarget.displayPath}",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Surface(
                            color = ObsidianCore,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StudioCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Run Gradle to generate & bundle the HTML report:",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "gradle :app:jacocoCinemaEngineReport :app:generateCoverageBadge",
                                    color = NeonEmerald,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val cmd = "gradle :app:jacocoCinemaEngineReport :app:generateCoverageBadge"
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Gradle JaCoCo Command", cmd))
                                    Toast.makeText(context, "Gradle command copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("jacoco_report_copy_cmd_btn")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy Command", color = CyberCyan, fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    onRefresh()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = StudioBackground),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("jacoco_report_recheck_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Re-check", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun openHtmlReportExternally(context: Context, htmlFile: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            htmlFile
        )
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "text/html")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(viewIntent, "Open JaCoCo HTML Report"))
    }.onFailure { err ->
        Toast.makeText(
            context,
            "No external HTML viewer available (${err.localizedMessage ?: "error"})",
            Toast.LENGTH_SHORT
        ).show()
    }
}
