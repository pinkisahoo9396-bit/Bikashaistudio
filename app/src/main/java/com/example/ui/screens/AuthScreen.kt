package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.findActivity
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

@Composable
fun AuthScreen(viewModel: CinemaStudioViewModel) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val isSigningIn by viewModel.isGoogleSignInLoading.collectAsState()
    val authError by viewModel.googleSignInError.collectAsState()
    val authStatusMessage by viewModel.googleSignInStatusMessage.collectAsState()

    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            color = StudioSurfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(36.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "BIKASH AI STUDIO IDENTITY",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Google OAuth Sign-Up & Sign-In • साइन-अप व साइन-इन",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        if (!authError.isNullOrBlank() || !authStatusMessage.isNullOrBlank()) {
            val isErr = !authError.isNullOrBlank()
            val accent = if (isErr) CrimsonRed else NeonEmerald
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_feedback_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = authError ?: authStatusMessage.orEmpty(),
                        color = TextPrimary,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { viewModel.clearGoogleAuthFeedback() },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Dismiss", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (currentUser != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NeonEmerald),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald)
                        Text("Active Authenticated Session", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Text("User ID: ${currentUser?.uid}", color = TextSecondary, fontSize = 11.sp)
                    Text("Email: ${currentUser?.email ?: "Google Account"}", color = TextPrimary, fontSize = 12.sp)
                    Text("Name: ${currentUser?.displayName ?: "Creator"}", color = CinemaGold, fontSize = 12.sp)
                    Text(
                        "Role: ${if (viewModel.authManager.isAdminUser()) "STUDIO ADMINISTRATOR" else "PRODUCER / CREATOR"}",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Sync Status: ${syncState::class.simpleName}", color = TextSecondary, fontSize = 10.sp)

                    HorizontalDivider(color = StudioCardBorder, thickness = 0.5.dp)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.navigateTo(AppScreen.USER_DASHBOARD) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("go_to_profile_button")
                        ) {
                            Text("Open Dashboard", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { viewModel.signOut() },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("auth_logout_button")
                        ) {
                            Text("Sign Out", color = CrimsonRed, fontSize = 11.sp)
                        }
                    }
                }
            }
        } else {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Sign up (new account) or sign in with your Google account via secure OAuth. No passwords or OTPs are ever asked in this app. Your data stays isolated under /users/{uid}.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )

                    Button(
                        onClick = {
                            val activity = context.findActivity()
                            if (activity != null) {
                                viewModel.signInWithGoogle(activity)
                            }
                        },
                        enabled = !isSigningIn,
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("google_credential_button")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                color = StudioBackground,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Signing in with Google...", color = StudioBackground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.AccountCircle, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Continue with Google (Sign Up / Sign In)", color = StudioBackground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("auth_continue_local_button")
                    ) {
                        Text("Continue in Local Offline Mode", color = TextPrimary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
