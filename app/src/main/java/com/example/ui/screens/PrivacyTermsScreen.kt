package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

@Composable
fun PrivacyTermsScreen(viewModel: CinemaStudioViewModel) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Privacy Policy, 1: Terms of Service, 2: Account Deletion
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deletionResultMessage by remember { mutableStateOf<String?>(null) }
    var deletionIsError by remember { mutableStateOf(false) }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeleteConfirmDialog = false },
            containerColor = StudioSurface,
            title = {
                Text(
                    "Confirm Permanent Account Deletion",
                    color = CrimsonRed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Text(
                    "This will permanently delete your signed-in Firebase account and clear stored Google credentials. If your session is old, Firebase will ask you to sign in again first.",
                    color = TextPrimary,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        isDeletingAccount = true
                        deletionResultMessage = null
                        deletionIsError = false
                        viewModel.deleteAccount(
                            onSuccess = {
                                isDeletingAccount = false
                                deletionIsError = false
                                deletionResultMessage = "Account deleted and session credentials cleared."
                            },
                            onError = { err ->
                                isDeletingAccount = false
                                deletionIsError = true
                                deletionResultMessage = err
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                    modifier = Modifier.testTag("delete_account_dialog_confirm_btn")
                ) {
                    Text("Delete Permanently", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirmDialog = false },
                    modifier = Modifier.testTag("delete_account_dialog_cancel_btn")
                ) {
                    Text("Cancel", color = TextSecondary, fontSize = 12.sp)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Tab Header
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = StudioSurface,
            contentColor = CinemaGold,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }) {
                Text("Privacy Policy", modifier = Modifier.padding(10.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }) {
                Text("Terms of Service", modifier = Modifier.padding(10.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }) {
                Text("Data Deletion", modifier = Modifier.padding(10.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Tab Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    PolicySection("1. OVERVIEW & IDENTITY", "BIKASH AI STUDIO – ADYA SUPREME CINEMA ENGINE is committed to protecting creator intellectual property and personal data. This policy outlines our telemetry, storage, and AI processing practices.")
                    PolicySection("2. DATA WE PROCESS", "• Account Information: Email, display name, and auth credentials stored securely in Firebase Authentication.\n• Project Data: Movie scripts, scene definitions, character DNA profiles stored in local Room DB and Cloud Firestore.\n• Telemetry: Token counts, generation latency, and estimated costs logged locally for transparency.\n• Hardware Telemetry: Motion sensor orientation utilized solely for on-device camera shake stabilization.")
                    PolicySection("3. ZERO THIRD-PARTY SELLING", "Your scripts, characters, voices, and rendered movie masters are NEVER sold, rented, or utilized to train general public AI models without explicit creator consent.")
                    PolicySection("4. SECURITY MEASURES", "All network communication uses TLS 1.3 encryption. API keys are managed exclusively via secure server-side infrastructure and Firebase App Check.")
                }
                1 -> {
                    PolicySection("1. ACCEPTABLE PRODUCTION USE", "Creators agree to use the 20 Supreme Cinema Engines in accordance with local and international entertainment regulations. Generating non-consensual deepfakes, violent hate propaganda, or defamatory media is strictly prohibited.")
                    PolicySection("2. INTELLECTUAL PROPERTY", "You retain 100% full commercial rights to original stories, characters, and rendered video assets generated under Creator, Professional, and Studio subscription plans.")
                    PolicySection("3. SUBSCRIPTION & CREDITS", "Subscription allowances renew monthly. Digital AI credits are consumed per generation stage and are refundable if a hardware or server render job encounters an error.")
                    PolicySection("4. DISCLAIMER OF AI GENERATION", "Neural models generate creative approximations. The studio makes no guarantee of factual historical accuracy or automated legal clearances for real-world trademarks.")
                }
                2 -> {
                    PolicySection("PERMANENT ACCOUNT & DATA REMOVAL", "In compliance with GDPR, CCPA, and Google Play Data Safety policies, you have the absolute right to permanently delete your account and all associated project assets.")

                    Card(
                        colors = CardDefaults.cardColors(containerColor = CrimsonRed.copy(alpha = 0.12f)),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CrimsonRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("DANGER ZONE: DELETE ACCOUNT", color = CrimsonRed, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            Text("This will purge your active Firebase Authentication account and clear stored credentials immediately. This action cannot be undone.", color = TextSecondary, fontSize = 10.sp)

                            Button(
                                onClick = { showDeleteConfirmDialog = true },
                                enabled = !isDeletingAccount,
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("delete_account_confirm_btn")
                            ) {
                                if (isDeletingAccount) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = TextPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Deleting Account...", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Text("Request Immediate Data Purge", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            deletionResultMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    color = if (deletionIsError) CrimsonRed else CinemaGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.testTag("delete_account_status_text")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicySection(title: String, body: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(body, color = TextPrimary, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}
