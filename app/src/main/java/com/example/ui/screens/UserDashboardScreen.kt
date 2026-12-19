package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun UserDashboardScreen(viewModel: CinemaStudioViewModel) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshMasterControlEcosystem()
    }

    val coroutineScope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsState()
    val activeProject by viewModel.activeProject.collectAsState()
    val subDetails by viewModel.subscriptionCreditManager.subscriptionDetails.collectAsState()
    val creditAccount by viewModel.subscriptionCreditManager.creditAccount.collectAsState()
    val snapshot by viewModel.masterControlSnapshot.collectAsState()
    val phase12Feedback by viewModel.phase12Feedback.collectAsState()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var editName by remember(currentUser?.displayName) { mutableStateOf(currentUser?.displayName ?: "") }
    var actionFeedback by remember { mutableStateOf<String?>(null) }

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
                Text("CREATOR PROFILE & ACCOUNT", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Black)
            }
            TextButton(onClick = { viewModel.navigateTo(AppScreen.MASTER_CONTROL_ECOSYSTEM) }) {
                Text("Master Control", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // User Profile Hero Card
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = StudioSurfaceVariant,
                            border = BorderStroke(1.5.dp, CinemaGold),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(28.dp))
                            }
                        }
                        Column {
                            Text(
                                text = currentUser?.displayName ?: "Local Studio Producer",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = currentUser?.email ?: "Not signed in (Local offline mode)",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Surface(
                        color = CinemaGold.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, CinemaGold),
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                            viewModel.navigateTo(AppScreen.SUBSCRIPTION)
                        }
                    ) {
                        Text(
                            text = subDetails.tier.title,
                            color = CinemaGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                HorizontalDivider(color = StudioCardBorder, thickness = 0.5.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit Profile", color = CyberCyan, fontSize = 11.sp)
                    }

                    if (viewModel.authManager.isAdminUser()) {
                        TextButton(
                            onClick = { viewModel.navigateTo(AppScreen.ADMIN_DASHBOARD) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("admin_console_button")
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Admin Console", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        TextButton(
                            onClick = { viewModel.navigateTo(AppScreen.AUTH) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("account_auth_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (currentUser == null) "Sign In" else "Session", color = CinemaGold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        if (actionFeedback != null || phase12Feedback != null) {
            Surface(
                color = CyberCyan.copy(alpha = 0.12f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = actionFeedback ?: phase12Feedback ?: "",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Real KPI Summary Cards Grid (computed from live Room + Storage)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(
                title = "AI CREDITS",
                value = "${snapshot.availableCredits}",
                subtitle = "Reserved: ${snapshot.reservedCredits} • Used: ${creditAccount.totalDeducted}",
                icon = Icons.Default.Bolt,
                tint = CinemaGold,
                modifier = Modifier.weight(1f).clickable { viewModel.navigateTo(AppScreen.SUBSCRIPTION) }
            )
            MetricCard(
                title = "PROJECTS",
                value = "${snapshot.totalProjects} / ${subDetails.tier.maxProjects}",
                subtitle = activeProject.title,
                icon = Icons.Default.MovieFilter,
                tint = CyberCyan,
                modifier = Modifier.weight(1f).clickable { viewModel.navigateTo(AppScreen.PROJECT_DASHBOARD) }
            )
        }

        val realUsedMb = String.format(Locale.US, "%.2f MB", snapshot.storageUsedMb)
        val realFreeMb = String.format(Locale.US, "%.0f MB free", snapshot.storageFreeMb)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(
                title = "STORAGE USED",
                value = realUsedMb,
                subtitle = realFreeMb,
                icon = Icons.Default.Storage,
                tint = NeonEmerald,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "MAX RESOLUTION",
                value = subDetails.tier.maxResolution,
                subtitle = if (subDetails.tier.watermarkFree) "No Watermark" else "Watermarked",
                icon = Icons.Default.HighQuality,
                tint = KineRed,
                modifier = Modifier.weight(1f).clickable { viewModel.navigateTo(AppScreen.SUBSCRIPTION) }
            )
        }

        // Data Export, Notifications & Account Privacy Controls
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ACCOUNT PORTABILITY, NOTIFICATIONS & PRIVACY", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.exportActiveProjectJsonData() },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("export_project_json_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export JSON Data", color = TextPrimary, fontSize = 11.sp)
                    }

                    Button(
                        onClick = { viewModel.navigateTo(AppScreen.MASTER_CONTROL_ECOSYSTEM) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("open_master_control_btn")
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Alerts (${snapshot.unreadNotifications})", color = TextPrimary, fontSize = 11.sp)
                    }
                }

                if (currentUser != null) {
                    OutlinedButton(
                        onClick = { showDeleteAccountDialog = true },
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("delete_account_btn")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Account Permanently", color = CrimsonRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Recent Credit Ledger
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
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
                    Text("RECENT CREDIT LEDGER", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${creditAccount.recentTransactions.size} records", color = TextSecondary, fontSize = 9.sp)
                }

                creditAccount.recentTransactions.take(4).forEach { tx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.description, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            Text(tx.type.name, color = TextSecondary, fontSize = 8.sp)
                        }
                        Text(
                            text = if (tx.amount > 0) "+${tx.amount}" else "${tx.amount}",
                            color = if (tx.amount > 0) NeonEmerald else CrimsonRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = StudioSurface,
            title = { Text("Edit Producer Profile", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text("Display Name", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaGold,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.authManager.updateProfile(
                            scope = coroutineScope,
                            displayName = editName,
                            photoUri = null,
                            onSuccess = {
                                actionFeedback = "Updated profile display name to '${editName.trim()}'."
                                showEditProfileDialog = false
                            },
                            onError = { err ->
                                actionFeedback = err
                                showEditProfileDialog = false
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold)
                ) {
                    Text("Save", color = StudioBackground, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            containerColor = StudioSurface,
            title = { Text("Delete Studio Account?", color = CrimsonRed, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    "This permanently deletes your Firebase authentication profile and signs you out. Local SQLite backups should be exported first.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.authManager.deleteAccount(
                            scope = coroutineScope,
                            onSuccess = {
                                actionFeedback = "Account deleted and session cleared."
                                showDeleteAccountDialog = false
                            },
                            onError = { err ->
                                actionFeedback = err
                                showDeleteAccountDialog = false
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("Delete Account", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Text(value, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Black)
            Text(subtitle, color = tint, fontSize = 9.sp)
        }
    }
}
