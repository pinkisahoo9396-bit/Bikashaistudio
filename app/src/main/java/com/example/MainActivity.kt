package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.screens.*
import com.example.ui.theme.*

import androidx.navigation.compose.rememberNavController
import android.app.Activity
import androidx.compose.ui.platform.LocalContext
import com.example.auth.findActivity
import com.example.data.repository.SyncState
import com.example.ui.navigation.NavigationHost
import com.example.ui.navigation.Screen
import com.example.qa57.Phase57CiEvidenceWriter
import com.example.util.configureAppCheck
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: CinemaStudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        Phase57CiEvidenceWriter.triggerIfAuthorizedDebugIntent(this, intent)
        enableEdgeToEdge()
        setContent {
            DarkCinematicTheme {
                MainAppContent(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
        Phase57CiEvidenceWriter.triggerIfAuthorizedDebugIntent(this, intent)
    }
}

@Composable
fun MainAppContent(viewModel: CinemaStudioViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val currentScreen by viewModel.currentScreen.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val generationProgress by viewModel.generationProgress.collectAsState()
    val generationMessage by viewModel.generationStatusMessage.collectAsState()
    val isOwnerMode by viewModel.isOwnerMode.collectAsState()
    val isOfflineMode by viewModel.isOfflineMode.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val isGoogleSignInLoading by viewModel.isGoogleSignInLoading.collectAsState()
    val googleSignInError by viewModel.googleSignInError.collectAsState()
    val googleSignInStatus by viewModel.googleSignInStatusMessage.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val alertUiState by viewModel.engineAlertUiState.collectAsState()
    var showSyncAuthDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.attemptSilentGoogleSignIn(context.findActivity())
    }

    // Synchronize ViewModel currentScreen changes (from dashboard cards, buttons, etc.) with NavController
    LaunchedEffect(currentScreen) {
        val targetRoute = appScreenToRoute(currentScreen)
        if (navController.currentDestination?.route != targetRoute) {
            navController.navigate(targetRoute) {
                launchSingleTop = true
                if (targetRoute == Screen.Dashboard.route) {
                    popUpTo(Screen.Dashboard.route) { inclusive = false }
                }
            }
        }
    }

    // Android predictive back navigation: return to Studio Dashboard if on subscreen
    BackHandler(enabled = currentScreen != AppScreen.DASHBOARD) {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = StudioBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBarRow(
                currentScreen = currentScreen,
                isOwnerMode = isOwnerMode,
                isOfflineMode = isOfflineMode,
                syncState = syncState,
                currentUser = currentUser,
                unacknowledgedAlertCount = alertUiState.unacknowledgedCount,
                hasCriticalAlert = alertUiState.criticalCount > 0,
                onAlertBadgeClick = {
                    viewModel.navigateTo(AppScreen.ENGINE_TELEMETRY)
                },
                onSyncClick = { showSyncAuthDialog = true },
                onHomeClick = {
                    viewModel.navigateTo(AppScreen.DASHBOARD)
                }
            )
        },
        bottomBar = {
            StudioBottomNavigation(
                currentScreen = currentScreen,
                onScreenSelected = { screen ->
                    viewModel.navigateTo(screen)
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // NavigationHost component using NavHost and Screen sealed class for 20 engines
            NavigationHost(
                navController = navController,
                viewModel = viewModel,
                startDestination = Screen.Dashboard.route
            )

            // Real-time visual alert toast banner from AlertingSystem
            AnimatedVisibility(
                visible = alertUiState.latestBannerAlert != null && currentScreen != AppScreen.ENGINE_TELEMETRY,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                alertUiState.latestBannerAlert?.let { bannerAlert ->
                    GlobalTelemetryAlertBanner(
                        alert = bannerAlert,
                        onInspect = {
                            viewModel.dismissEngineAlertBanner()
                            viewModel.navigateTo(AppScreen.ENGINE_TELEMETRY)
                        },
                        onDismiss = {
                            viewModel.dismissEngineAlertBanner()
                        }
                    )
                }
            }

            // AI Generation Progress Dialog
            if (isGenerating) {
                AiGenerationModal(
                    progress = generationProgress,
                    message = generationMessage,
                    onCancel = { viewModel.cancelAiGeneration() }
                )
            }

            // Persistence & Google Authentication Modal
            if (showSyncAuthDialog) {
                SyncAuthDialog(
                    syncState = syncState,
                    currentUser = currentUser,
                    isSigningIn = isGoogleSignInLoading,
                    authError = googleSignInError,
                    authStatusMessage = googleSignInStatus,
                    onDismiss = {
                        viewModel.clearGoogleAuthFeedback()
                        showSyncAuthDialog = false
                    },
                    onSignIn = {
                        context.findActivity()?.let { activity ->
                            viewModel.signInWithGoogle(activity)
                        }
                    },
                    onSignOut = {
                        viewModel.signOut()
                    },
                    onForceSync = {
                        viewModel.syncPendingStatesNow()
                    }
                )
            }
        }
    }
}

@Composable
private fun TopAppBarRow(
    currentScreen: AppScreen,
    isOwnerMode: Boolean,
    isOfflineMode: Boolean,
    syncState: SyncState,
    currentUser: com.google.firebase.auth.FirebaseUser?,
    unacknowledgedAlertCount: Int,
    hasCriticalAlert: Boolean,
    onAlertBadgeClick: () -> Unit,
    onSyncClick: () -> Unit,
    onHomeClick: () -> Unit
) {
    Surface(
        color = StudioSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onHomeClick, modifier = Modifier.testTag("home_icon_button")) {
                    Icon(
                        imageVector = Icons.Default.MovieCreation,
                        contentDescription = "Home",
                        tint = KineRed,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = currentScreen.title,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ADYA SUPREME CINEMA ENGINE",
                        color = CinemaGold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (unacknowledgedAlertCount > 0) {
                    val alertTint = if (hasCriticalAlert) AdyaElectricRed else AdyaNeonOrange
                    Surface(
                        color = alertTint.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(4.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, alertTint.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onAlertBadgeClick() }
                            .testTag("top_bar_alert_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = "Active engine telemetry alerts",
                                tint = alertTint,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$unacknowledgedAlertCount ALERT",
                                color = alertTint,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                // Room & Firestore Cloud Sync Status Badge
                Surface(
                    color = when (syncState) {
                        is SyncState.Synced -> NeonEmerald.copy(alpha = 0.18f)
                        is SyncState.Syncing -> CinemaGold.copy(alpha = 0.18f)
                        else -> CyberCyan.copy(alpha = 0.18f)
                    },
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { onSyncClick() }.testTag("sync_status_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = when (syncState) {
                                is SyncState.Synced -> Icons.Default.CloudDone
                                is SyncState.Syncing -> Icons.Default.Sync
                                else -> Icons.Default.CloudQueue
                            },
                            contentDescription = "Cloud Status",
                            tint = when (syncState) {
                                is SyncState.Synced -> NeonEmerald
                                is SyncState.Syncing -> CinemaGold
                                else -> CyberCyan
                            },
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = when (syncState) {
                                is SyncState.Synced -> "FIRESTORE"
                                is SyncState.Syncing -> "SYNCING"
                                is SyncState.OfflineLocal -> "ROOM DB"
                                else -> "PERSISTENCE"
                            },
                            color = when (syncState) {
                                is SyncState.Synced -> NeonEmerald
                                is SyncState.Syncing -> CinemaGold
                                else -> CyberCyan
                            },
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    color = if (currentUser != null) NeonEmerald.copy(alpha = 0.2f) else CinemaGold.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { onSyncClick() }.testTag("auth_status_chip")
                ) {
                    Text(
                        text = if (currentUser != null) (currentUser.displayName ?: "GOOGLE SYNCED") else "SIGN IN",
                        color = if (currentUser != null) NeonEmerald else CinemaGold,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlobalTelemetryAlertBanner(
    alert: com.example.engines.EnginePerformanceAlert,
    onInspect: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = if (alert.severity == com.example.engines.AlertSeverity.CRITICAL) {
        AdyaElectricRed
    } else {
        AdyaNeonOrange
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = StudioSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("global_telemetry_alert_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.NotificationsActive,
                contentDescription = "Threshold Alert",
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${alert.severity.label} • Engine #${alert.engineNumber} (${alert.metricType.label})",
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = alert.message,
                    color = TextPrimary,
                    fontSize = 11.sp,
                    maxLines = 2
                )
            }
            TextButton(
                onClick = onInspect,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("global_alert_inspect_button")
            ) {
                Text("Inspect", color = NeonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("global_alert_dismiss_button")
            ) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss Alert", tint = TextSecondary)
            }
        }
    }
}

@Composable
fun SyncAuthDialog(
    syncState: SyncState,
    currentUser: com.google.firebase.auth.FirebaseUser?,
    isSigningIn: Boolean = false,
    authError: String? = null,
    authStatusMessage: String? = null,
    onDismiss: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onForceSync: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = StudioSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.CloudSync, contentDescription = null, tint = CinemaGold)
                        Text(
                            text = "Cinema Persistence & Cloud Sync",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                HorizontalDivider(color = StudioCardBorder, thickness = 0.5.dp)

                // Room Local Persistence Status Card
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Storage, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Room Database Cache (SQLite)", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("All 20 Supreme Engines cached locally for zero-latency offline access.", color = TextSecondary, fontSize = 9.sp)
                        }
                    }
                }

                // Cloud Firestore Status Card
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = when (syncState) {
                                is SyncState.Synced -> Icons.Default.CheckCircle
                                is SyncState.Syncing -> Icons.Default.Sync
                                else -> Icons.Default.CloudOff
                            },
                            contentDescription = null,
                            tint = if (syncState is SyncState.Synced) NeonEmerald else CinemaGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text("Cloud Firestore Enterprise", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            val statusDescription = when (syncState) {
                                is SyncState.Synced -> "Bi-directional real-time snapshot sync active."
                                is SyncState.Syncing -> "Synchronizing pending mutations to Firestore..."
                                is SyncState.OfflineLocal -> "Offline mode: local changes queued for next sync."
                                is SyncState.Error -> (syncState as SyncState.Error).message
                                else -> "Ready to synchronize."
                            }
                            Text(statusDescription, color = TextSecondary, fontSize = 9.sp)
                        }
                    }
                }

                // Google Authentication Section
                Surface(
                    color = StudioCardBackground,
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "GOOGLE AUTHENTICATION (CREDENTIAL MANAGER)",
                            color = TextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )

                        if (!authError.isNullOrBlank()) {
                            Text(
                                text = authError,
                                color = CrimsonRed,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        } else if (!authStatusMessage.isNullOrBlank()) {
                            Text(
                                text = authStatusMessage,
                                color = NeonEmerald,
                                fontSize = 10.sp
                            )
                        }

                        if (currentUser != null) {
                            Text(
                                text = "Signed in as: ${currentUser.email ?: currentUser.displayName ?: "Authenticated Creator"}",
                                color = NeonEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onForceSync,
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("force_sync_button")
                                ) {
                                    Icon(Icons.Default.Sync, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Force Sync Now", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("sign_out_button")
                                ) {
                                    Text("Sign Out", color = TextPrimary, fontSize = 10.sp)
                                }
                            }
                        } else {
                            Text(
                                text = "Sign in to backup and synchronize your 20 engine project configurations across devices.",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                            Button(
                                onClick = onSignIn,
                                enabled = !isSigningIn,
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("google_sign_in_button")
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        color = StudioBackground,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Signing in...", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Default.AccountCircle, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sign in with Google", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioBottomNavigation(
    currentScreen: AppScreen,
    onScreenSelected: (AppScreen) -> Unit
) {
    Surface(
        color = StudioSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppScreen.values().forEach { screen ->
                val isSelected = currentScreen == screen
                val icon = when (screen) {
                    AppScreen.DASHBOARD -> Icons.Default.Dashboard
                    AppScreen.SUPREME_ENGINES -> Icons.Default.Hub
                    AppScreen.ONE_CLICK_STUDIO -> Icons.Default.AutoAwesomeMotion
                    AppScreen.AI_STUDIO -> Icons.Default.AutoAwesome
                    AppScreen.EDITOR -> Icons.Default.MovieFilter
                    AppScreen.TIMELINE_EDITOR -> Icons.Default.ViewTimeline
                    AppScreen.COMMAND_CENTER -> Icons.Default.Analytics
                    AppScreen.AI_MODELS_HUB -> Icons.Default.IntegrationInstructions
                    AppScreen.CHARACTERS -> Icons.Default.Face
                    AppScreen.MY_PROJECTS -> Icons.Default.VideoLibrary
                    AppScreen.CENSOR -> Icons.Default.Verified
                    AppScreen.DISTRIBUTION -> Icons.Default.Publish
                    AppScreen.SHIELD -> Icons.Default.Security
                    AppScreen.STORY_GENERATOR -> Icons.Default.AutoStories
                    AppScreen.SCREENPLAY_EDITOR -> Icons.Default.Description
                    AppScreen.DIALOGUE_STUDIO -> Icons.Default.Forum
                    AppScreen.CHARACTER_DNA_STUDIO -> Icons.Default.Fingerprint
                    AppScreen.STORYBOARD_STUDIO -> Icons.Default.PhotoLibrary
                    AppScreen.IMAGE_STUDIO -> Icons.Default.Image
                    AppScreen.VIDEO_STUDIO -> Icons.Default.MovieCreation
                    AppScreen.MODEL_SELECTION -> Icons.Default.Hub
                    AppScreen.PROVIDER_CONFIGURATION -> Icons.Default.Settings
                    AppScreen.GENERATION_QUEUE -> Icons.Default.Schedule
                    AppScreen.GENERATION_HISTORY -> Icons.Default.History
                    AppScreen.SCENE_GENERATION_WORKSPACE -> Icons.Default.Theaters
                    AppScreen.GENERATED_ASSETS_GALLERY -> Icons.Default.PhotoLibrary
                    AppScreen.PRODUCTION_MANAGER -> Icons.Default.PrecisionManufacturing
                    AppScreen.DIAGNOSTIC_REPORT -> Icons.Default.Analytics
                    AppScreen.PRODUCTION_DASHBOARD -> Icons.Default.Speed
                    AppScreen.API_DASHBOARD -> Icons.Default.BarChart
                    AppScreen.ONBOARDING -> Icons.Default.AutoAwesomeMotion
                    AppScreen.AUTH -> Icons.Default.Lock
                    AppScreen.USER_DASHBOARD -> Icons.Default.AccountCircle
                    AppScreen.SUBSCRIPTION -> Icons.Default.Stars
                    AppScreen.ADMIN_DASHBOARD -> Icons.Default.AdminPanelSettings
                    AppScreen.PRIVACY_TERMS -> Icons.Default.PrivacyTip
                    AppScreen.ABOUT_APP -> Icons.Default.Info
                    AppScreen.AI_DIRECTOR_CONSOLE -> Icons.Default.AutoAwesome
                    AppScreen.API_KEY_SENTINEL_VIDEO -> Icons.Default.VpnKey
                    AppScreen.ENGINE_TELEMETRY -> Icons.Default.Timeline
                    AppScreen.EXPORT_PRESETS -> Icons.Default.AspectRatio
                    AppScreen.PROJECT_DASHBOARD -> Icons.Default.FolderSpecial
                    AppScreen.SCRIPT_TO_CINEMA -> Icons.Default.AutoStories
                    AppScreen.PRODUCTION_CONTROL_CENTER -> Icons.Default.PrecisionManufacturing
                    AppScreen.CREATIVE_CONTROL_ROOM -> Icons.Default.AutoFixHigh
                    AppScreen.MASTER_CONTROL_ECOSYSTEM -> Icons.Default.Hub
                    AppScreen.CINEMA_ENGINE_REGISTRY -> Icons.Default.Verified
                    AppScreen.VISUAL_PRODUCTION_STUDIO -> Icons.Default.MovieCreation
                    AppScreen.CHARACTER_CONSISTENCY_HUB -> Icons.Default.Fingerprint
                    AppScreen.STORY_TO_MOVIE_STUDIO -> Icons.Default.Theaters
                    AppScreen.VOICE_LIPSYNC_CONTROL_ROOM -> Icons.Default.RecordVoiceOver
                    AppScreen.MUSIC_SOUND_STUDIO -> Icons.Default.LibraryMusic
                    AppScreen.VFX_CONTROL_ROOM -> Icons.Default.BlurOn
                    AppScreen.POST_PRODUCTION_STUDIO -> Icons.Default.MovieFilter
                    AppScreen.ENGINE_07_WORLD_BUILDING -> Icons.Default.Public
                    AppScreen.AI_COLOR_GRADE -> Icons.Default.Palette
                    AppScreen.PROJECT_GALLERY -> Icons.Default.PhotoLibrary
                    AppScreen.TEMPLATE_GALLERY -> Icons.Default.DashboardCustomize
                    AppScreen.PHASE23_VIDEO_ENGINE -> Icons.Default.MovieCreation
                    AppScreen.PHASE24_AUDIO_ENGINE -> Icons.Default.RecordVoiceOver
                    AppScreen.PHASE25_MOVIE_ORCHESTRATOR -> Icons.Default.AutoAwesomeMotion
                    AppScreen.GLOBAL_PARTNERSHIP_CENTER -> Icons.Default.Public
                    AppScreen.MARKETING_REVENUE_CENTER -> Icons.Default.Campaign
                    AppScreen.AI_CEO_COMMAND_CENTER -> Icons.Default.AutoAwesome
                    AppScreen.REAL_WORLD_OPERATIONS_CENTER -> Icons.Default.Hub
                    AppScreen.MAYAVI_CINEMA_ECOSYSTEM -> Icons.Default.MovieCreation
                    AppScreen.SELF_EVOLVING_INTELLIGENCE -> Icons.Default.Build
                    AppScreen.MAYAVI_DIGITAL_INTELLIGENCE -> Icons.Default.Public
                    AppScreen.SUPREME_MOVIE_STUDIO -> Icons.Default.MovieCreation
                    AppScreen.PAABXSTREEM_OTT -> Icons.Default.LiveTv
                    AppScreen.EMPIRE_OS -> Icons.Default.Public
                    AppScreen.SUPREME_AI_CEO -> Icons.Default.AutoAwesome
                    AppScreen.SERIAL_TV_NETWORK -> Icons.Default.LiveTv
                    AppScreen.GPU_GRANTS_CENTER -> Icons.Default.Memory
                    AppScreen.FINANCE_CEO_CENTER -> Icons.Default.AccountBalance
                    AppScreen.AI_COMPANY_BRAIN -> Icons.Default.Hub
                    AppScreen.GLOBAL_PREMIERE_CENTER -> Icons.Default.Public
                    AppScreen.GLOBAL_INFRA_CENTER -> Icons.Default.Dns
                    AppScreen.LEGAL_MAYAVI_STUDIO -> Icons.Default.Gavel
                    AppScreen.ZERO_COST_GENIUS -> Icons.Default.Bolt
                    AppScreen.AUTONOMOUS_QA_CENTER -> Icons.Default.Devices
                    AppScreen.MAYAVI_TESTING_ECOSYSTEM -> Icons.Default.VerifiedUser
                    AppScreen.MISS_U_TOO_X_OTT -> Icons.Default.LiveTv
                    AppScreen.MOVIE_TRANSFORMATION_STUDIO -> Icons.Default.AutoFixHigh
                    AppScreen.SUPREME_SAMYAM_BRAIN -> Icons.Default.Psychology
                    AppScreen.ADYA_SONGS_STUDIO -> Icons.Default.MusicNote
                    AppScreen.MULTILINGUAL_CAPTION_ENGINE -> Icons.Default.Subtitles
                    AppScreen.ANDROID_WORKSTATION -> Icons.Default.Memory
                    AppScreen.SUPREME_CEO_24_HUB -> Icons.Default.Hub
                    AppScreen.DRAMA_MAKER_STUDIO -> Icons.Default.TheaterComedy
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) CinemaGold else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        ),
                    color = if (isSelected) StudioSurfaceVariant else Color.Transparent,
                    onClick = { onScreenSelected(screen) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = screen.title,
                            tint = if (isSelected) CinemaGold else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when (screen) {
                                AppScreen.DASHBOARD -> "Dashboard"
                                AppScreen.SUPREME_ENGINES -> "20 Engines"
                                AppScreen.ONE_CLICK_STUDIO -> "1-Click"
                                AppScreen.AI_STUDIO -> "AI Director"
                                AppScreen.EDITOR -> "Film Editor"
                                AppScreen.TIMELINE_EDITOR -> "Timeline"
                                AppScreen.COMMAND_CENTER -> "Command"
                                AppScreen.AI_MODELS_HUB -> "AI Models"
                                AppScreen.CHARACTERS -> "Character Swap"
                                AppScreen.MY_PROJECTS -> "Projects"
                                AppScreen.CENSOR -> "Censor"
                                AppScreen.DISTRIBUTION -> "Publish"
                                AppScreen.SHIELD -> "Shield"
                                AppScreen.STORY_GENERATOR -> "Story AI"
                                AppScreen.SCREENPLAY_EDITOR -> "Screenplay"
                                AppScreen.DIALOGUE_STUDIO -> "Hindi Dialogue"
                                AppScreen.CHARACTER_DNA_STUDIO -> "Character DNA"
                                AppScreen.STORYBOARD_STUDIO -> "Storyboard"
                                AppScreen.IMAGE_STUDIO -> "Image Studio"
                                AppScreen.VIDEO_STUDIO -> "Video Studio"
                                AppScreen.MODEL_SELECTION -> "Models"
                                AppScreen.PROVIDER_CONFIGURATION -> "Provider Config"
                                AppScreen.GENERATION_QUEUE -> "Job Queue"
                                AppScreen.GENERATION_HISTORY -> "Job History"
                                AppScreen.SCENE_GENERATION_WORKSPACE -> "Scene Workspace"
                                AppScreen.GENERATED_ASSETS_GALLERY -> "Asset Vault"
                                AppScreen.PRODUCTION_MANAGER -> "Production Mgr"
                                AppScreen.DIAGNOSTIC_REPORT -> "Diagnostics"
                                AppScreen.PRODUCTION_DASHBOARD -> "Production Dash"
                                AppScreen.API_DASHBOARD -> "API Usage"
                                AppScreen.ONBOARDING -> "Onboarding"
                                AppScreen.AUTH -> "Sign In"
                                AppScreen.USER_DASHBOARD -> "Profile"
                                AppScreen.SUBSCRIPTION -> "Plans"
                                AppScreen.ADMIN_DASHBOARD -> "Admin"
                                AppScreen.PRIVACY_TERMS -> "Privacy"
                                AppScreen.ABOUT_APP -> "About"
                                AppScreen.AI_DIRECTOR_CONSOLE -> "AI Director"
                                AppScreen.API_KEY_SENTINEL_VIDEO -> "Key & Video"
                                AppScreen.ENGINE_TELEMETRY -> "Telemetry"
                                AppScreen.EXPORT_PRESETS -> "Presets"
                                AppScreen.PROJECT_DASHBOARD -> "Projects Dash"
                                AppScreen.SCRIPT_TO_CINEMA -> "Script2Film"
                                AppScreen.PRODUCTION_CONTROL_CENTER -> "Director Hub"
                                AppScreen.CREATIVE_CONTROL_ROOM -> "Control Room"
                                AppScreen.MASTER_CONTROL_ECOSYSTEM -> "Master Hub"
                                AppScreen.CINEMA_ENGINE_REGISTRY -> "Readiness"
                                AppScreen.VISUAL_PRODUCTION_STUDIO -> "4K Studio"
                                AppScreen.CHARACTER_CONSISTENCY_HUB -> "Char DNA+"
                                AppScreen.STORY_TO_MOVIE_STUDIO -> "Story2Film"
                                AppScreen.VOICE_LIPSYNC_CONTROL_ROOM -> "Voice/Sync"
                                AppScreen.MUSIC_SOUND_STUDIO -> "Music/SFX"
                                AppScreen.VFX_CONTROL_ROOM -> "VFX Room"
                                AppScreen.POST_PRODUCTION_STUDIO -> "Post-Prod"
                                AppScreen.ENGINE_07_WORLD_BUILDING -> "World Lore"
                                AppScreen.AI_COLOR_GRADE -> "AI Grade"
                                AppScreen.PROJECT_GALLERY -> "Gallery"
                                AppScreen.TEMPLATE_GALLERY -> "Templates"
                                AppScreen.PHASE23_VIDEO_ENGINE -> "Real Video"
                                AppScreen.PHASE24_AUDIO_ENGINE -> "Audio Studio"
                                AppScreen.PHASE25_MOVIE_ORCHESTRATOR -> "Movie Master"
                                AppScreen.GLOBAL_PARTNERSHIP_CENTER -> "Partnerships"
                                AppScreen.MARKETING_REVENUE_CENTER -> "Marketing"
                                AppScreen.AI_CEO_COMMAND_CENTER -> "AI CEO"
                                AppScreen.REAL_WORLD_OPERATIONS_CENTER -> "Real Ops"
                                AppScreen.MAYAVI_CINEMA_ECOSYSTEM -> "Mayavi AI"
                                AppScreen.SELF_EVOLVING_INTELLIGENCE -> "Self-Evolve"
                                AppScreen.MAYAVI_DIGITAL_INTELLIGENCE -> "Mayavi Intel"
                                AppScreen.SUPREME_MOVIE_STUDIO -> "Supreme Film"
                                AppScreen.PAABXSTREEM_OTT -> "PaAbXstreem"
                                AppScreen.EMPIRE_OS -> "Empire OS"
                                AppScreen.SUPREME_AI_CEO -> "Supreme CEO"
                                AppScreen.SERIAL_TV_NETWORK -> "Serial TV"
                                AppScreen.GPU_GRANTS_CENTER -> "GPU Grants"
                                AppScreen.FINANCE_CEO_CENTER -> "Finance CEO"
                                AppScreen.AI_COMPANY_BRAIN -> "AI Brain"
                                AppScreen.GLOBAL_PREMIERE_CENTER -> "Premiere TV"
                                AppScreen.GLOBAL_INFRA_CENTER -> "Global Infra"
                                AppScreen.LEGAL_MAYAVI_STUDIO -> "Mayavi Legal"
                                AppScreen.ZERO_COST_GENIUS -> "Zero-Cost"
                                AppScreen.AUTONOMOUS_QA_CENTER -> "Auto QA"
                                AppScreen.MAYAVI_TESTING_ECOSYSTEM -> "QA CEO"
                                AppScreen.MISS_U_TOO_X_OTT -> "MISS U TOO X"
                                AppScreen.MOVIE_TRANSFORMATION_STUDIO -> "Transform"
                                AppScreen.SUPREME_SAMYAM_BRAIN -> "Samyam"
                                AppScreen.ADYA_SONGS_STUDIO -> "Songs AI"
                                AppScreen.MULTILINGUAL_CAPTION_ENGINE -> "Captions AI"
                                AppScreen.ANDROID_WORKSTATION -> "Workstation"
                                AppScreen.SUPREME_CEO_24_HUB -> "CEO 24"
                                AppScreen.DRAMA_MAKER_STUDIO -> "Drama Maker"
                            },
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontSize = 9.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiGenerationModal(
    progress: Float,
    message: String,
    onCancel: () -> Unit
) {
    Dialog(onDismissRequest = onCancel) {
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            shape = RoundedCornerShape(12.dp),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                brush = Brush.horizontalGradient(listOf(KineOrange, KineRed, CinemaGold))
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("ai_generation_modal")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { progress },
                        color = KineRed,
                        trackColor = StudioSurfaceVariant,
                        strokeWidth = 5.dp,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        color = CinemaGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "AI DIRECTOR RENDERING ENGINE",
                    color = TextPrimary,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    letterSpacing = 0.5.sp
                )

                Text(
                    text = message,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Text("Direct Sensor Motion: Synced", fontSize = 8.sp, color = CyberCyan)
                    Text("Auto-Healing: 100%", fontSize = 8.sp, color = NeonEmerald)
                }

                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cancel_ai_generation_button")
                ) {
                    Text("Cancel", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun appScreenToRoute(screen: AppScreen): String = when (screen) {
    AppScreen.DASHBOARD -> Screen.Dashboard.route
    AppScreen.SUPREME_ENGINES -> Screen.SupremeEnginesHub.route
    AppScreen.ONE_CLICK_STUDIO -> Screen.OneClickStudio.route
    AppScreen.AI_STUDIO -> Screen.AiDirectorStudio.route
    AppScreen.EDITOR -> Screen.FilmEditor.route
    AppScreen.TIMELINE_EDITOR -> Screen.TimelineEditor.route
    AppScreen.COMMAND_CENTER -> Screen.CommandCenter.route
    AppScreen.AI_MODELS_HUB -> Screen.AiModelsHub.route
    AppScreen.CHARACTERS -> Screen.CharacterDnaStudio.route
    AppScreen.MY_PROJECTS -> Screen.MyProjectsVault.route
    AppScreen.CENSOR -> Screen.CensorCertificate.route
    AppScreen.DISTRIBUTION -> Screen.DistributionPublish.route
    AppScreen.SHIELD -> Screen.SensorSelfHealing.route
    AppScreen.STORY_GENERATOR -> Screen.StoryGenerator.route
    AppScreen.SCREENPLAY_EDITOR -> Screen.ScreenplayEditor.route
    AppScreen.DIALOGUE_STUDIO -> Screen.DialogueStudio.route
    AppScreen.CHARACTER_DNA_STUDIO -> Screen.CharacterDnaDedicated.route
    AppScreen.STORYBOARD_STUDIO -> Screen.StoryboardStudio.route
    AppScreen.IMAGE_STUDIO -> Screen.ImageStudio.route
    AppScreen.VIDEO_STUDIO -> Screen.VideoStudio.route
    AppScreen.MODEL_SELECTION -> Screen.ModelSelection.route
    AppScreen.PROVIDER_CONFIGURATION -> Screen.ProviderConfiguration.route
    AppScreen.GENERATION_QUEUE -> Screen.GenerationQueue.route
    AppScreen.GENERATION_HISTORY -> Screen.GenerationHistory.route
    AppScreen.SCENE_GENERATION_WORKSPACE -> Screen.SceneGenerationWorkspace.route
    AppScreen.GENERATED_ASSETS_GALLERY -> Screen.GeneratedAssetsGallery.route
    AppScreen.PRODUCTION_MANAGER -> Screen.ProductionManager.route
    AppScreen.DIAGNOSTIC_REPORT -> Screen.DiagnosticReport.route
    AppScreen.PRODUCTION_DASHBOARD -> Screen.ProductionDashboard.route
    AppScreen.API_DASHBOARD -> Screen.ApiDashboard.route
    AppScreen.ONBOARDING -> Screen.Onboarding.route
    AppScreen.AUTH -> Screen.Auth.route
    AppScreen.USER_DASHBOARD -> Screen.UserProfile.route
    AppScreen.SUBSCRIPTION -> Screen.Subscriptions.route
    AppScreen.ADMIN_DASHBOARD -> Screen.AdminDashboard.route
    AppScreen.PRIVACY_TERMS -> Screen.PrivacyTerms.route
    AppScreen.ABOUT_APP -> Screen.About.route
    AppScreen.AI_DIRECTOR_CONSOLE -> Screen.AiDirectorConsole.route
    AppScreen.API_KEY_SENTINEL_VIDEO -> Screen.ApiKeySentinelVideo.route
    AppScreen.ENGINE_TELEMETRY -> Screen.EngineTelemetry.route
    AppScreen.EXPORT_PRESETS -> Screen.ExportPresets.route
    AppScreen.PROJECT_DASHBOARD -> Screen.ProjectDashboard.route
    AppScreen.SCRIPT_TO_CINEMA -> Screen.ScriptToCinema.route
    AppScreen.PRODUCTION_CONTROL_CENTER -> Screen.ProductionControlCenter.route
    AppScreen.CREATIVE_CONTROL_ROOM -> Screen.CreativeControlRoom.route
    AppScreen.MASTER_CONTROL_ECOSYSTEM -> Screen.MasterControlEcosystem.route
    AppScreen.CINEMA_ENGINE_REGISTRY -> Screen.CinemaEngineRegistry.route
    AppScreen.VISUAL_PRODUCTION_STUDIO -> Screen.VisualProductionStudio.route
    AppScreen.CHARACTER_CONSISTENCY_HUB -> Screen.CharacterConsistencyHub.route
    AppScreen.STORY_TO_MOVIE_STUDIO -> Screen.StoryToMovieStudio.route
    AppScreen.VOICE_LIPSYNC_CONTROL_ROOM -> Screen.VoiceLipSyncControlRoom.route
    AppScreen.MUSIC_SOUND_STUDIO -> Screen.MusicSoundStudio.route
    AppScreen.VFX_CONTROL_ROOM -> Screen.VfxControlRoom.route
    AppScreen.POST_PRODUCTION_STUDIO -> Screen.PostProductionStudio.route
    AppScreen.ENGINE_07_WORLD_BUILDING -> Screen.Engine07WorldBuilding.route
    AppScreen.AI_COLOR_GRADE -> Screen.AiColorGrade.route
    AppScreen.PROJECT_GALLERY -> Screen.ProjectGallery.route
    AppScreen.TEMPLATE_GALLERY -> Screen.TemplateGallery.route
    AppScreen.PHASE23_VIDEO_ENGINE -> Screen.Phase23VideoEngine.route
    AppScreen.PHASE24_AUDIO_ENGINE -> Screen.Phase24AudioEngine.route
    AppScreen.PHASE25_MOVIE_ORCHESTRATOR -> Screen.Phase25MovieOrchestrator.route
    AppScreen.GLOBAL_PARTNERSHIP_CENTER -> Screen.GlobalPartnershipCenter.route
    AppScreen.MARKETING_REVENUE_CENTER -> Screen.MarketingRevenueCenter.route
    AppScreen.AI_CEO_COMMAND_CENTER -> Screen.AiCeoCommandCenter.route
    AppScreen.REAL_WORLD_OPERATIONS_CENTER -> Screen.RealWorldOperationsCenter.route
    AppScreen.MAYAVI_CINEMA_ECOSYSTEM -> Screen.MayaviCinemaEcosystem.route
    AppScreen.SELF_EVOLVING_INTELLIGENCE -> Screen.SelfEvolvingIntelligence.route
    AppScreen.MAYAVI_DIGITAL_INTELLIGENCE -> Screen.MayaviDigitalIntelligence.route
    AppScreen.SUPREME_MOVIE_STUDIO -> Screen.SupremeMovieStudio.route
    AppScreen.PAABXSTREEM_OTT -> Screen.PaAbXstreemOtt.route
    AppScreen.EMPIRE_OS -> Screen.EmpireOs.route
    AppScreen.SUPREME_AI_CEO -> Screen.SupremeAiCeo.route
    AppScreen.SERIAL_TV_NETWORK -> Screen.SerialTvNetwork.route
    AppScreen.GPU_GRANTS_CENTER -> Screen.GpuGrantsCenter.route
    AppScreen.FINANCE_CEO_CENTER -> Screen.FinanceCeoCenter.route
    AppScreen.AI_COMPANY_BRAIN -> Screen.AiCompanyBrain.route
    AppScreen.GLOBAL_PREMIERE_CENTER -> Screen.GlobalPremiereCenter.route
    AppScreen.GLOBAL_INFRA_CENTER -> Screen.GlobalInfraCenter.route
    AppScreen.LEGAL_MAYAVI_STUDIO -> Screen.LegalMayaviStudio.route
    AppScreen.ZERO_COST_GENIUS -> Screen.ZeroCostGenius.route
    AppScreen.AUTONOMOUS_QA_CENTER -> Screen.AutonomousQaCenter.route
    AppScreen.MAYAVI_TESTING_ECOSYSTEM -> Screen.MayaviTestingEcosystem.route
    AppScreen.MISS_U_TOO_X_OTT -> Screen.MissUTooXOtt.route
    AppScreen.MOVIE_TRANSFORMATION_STUDIO -> Screen.MovieTransformationStudio.route
    AppScreen.SUPREME_SAMYAM_BRAIN -> Screen.SupremeSamyamBrain.route
    AppScreen.ADYA_SONGS_STUDIO -> Screen.AdyaSongsStudio.route
    AppScreen.MULTILINGUAL_CAPTION_ENGINE -> Screen.MultilingualCaptionEngine.route
    AppScreen.ANDROID_WORKSTATION -> Screen.AndroidWorkstation.route
    AppScreen.SUPREME_CEO_24_HUB -> Screen.SupremeCeo24Hub.route
    AppScreen.DRAMA_MAKER_STUDIO -> Screen.DramaMakerStudio.route
}

