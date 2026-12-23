package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.security.EncryptedSecretManager
import com.example.supremeceo42.AuthorizedGmailService
import com.example.supremeceo42.AutonomousSecureSessionManager
import com.example.supremeceo42.GmailOAuthStateSnapshot
import com.example.supremeceo42.ManagedAccountSlot
import com.example.supremeceo42.ManagedSessionState
import com.example.supremeceo42.SessionHealthSnapshot
import kotlinx.coroutines.launch

private const val KEY_GITHUB_OAUTH_PUBLIC_CLIENT_ID = "github_oauth_public_client_id"

/**
 * Live AndroidKeyStore AES-256-GCM Encrypted Session Vault monitor and official GitHub OAuth
 * Device Flow panel (zero passwords, zero OTPs, zero hardcoded secrets, zero fake logins).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EncryptedSessionVaultPanel(
    isBusy: Boolean,
    onStatusMessage: (GmailOAuthStateSnapshot, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapshots by AutonomousSecureSessionManager.healthSnapshots.collectAsState()
    var showGitHubSetup by rememberSaveable { mutableStateOf(false) }
    var githubClientId by rememberSaveable { mutableStateOf("") }
    var pendingDeviceCode by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingUserCode by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingVerifyUri by rememberSaveable { mutableStateOf<String?>(null) }
    var vaultStatusHindi by rememberSaveable { mutableStateOf("") }
    var localWorking by remember { mutableStateOf(false) }

    LaunchedEffect(ctx) {
        val restored = runCatching { AuthorizedGmailService.restoreActiveSessionsFromVault(ctx) }.getOrNull()
        runCatching { AutonomousSecureSessionManager.refreshHealthMap(ctx) }
        val savedClientId = runCatching {
            EncryptedSecretManager.getInstance(ctx).getSecret(KEY_GITHUB_OAUTH_PUBLIC_CLIENT_ID).orEmpty()
        }.getOrDefault("")
        if (githubClientId.isBlank() && savedClientId.isNotBlank()) {
            githubClientId = savedClientId
        }
        if (restored != null && restored.isAuthorizedOnDevice) {
            onStatusMessage(restored, restored.statusMessageHindi, "Restored active encrypted Gmail OAuth session.")
        }
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("encrypted_session_vault_panel")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = "Encrypted OAuth session vault",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "एन्क्रिप्टेड सत्र वॉल्ट • लाइव स्वास्थ्य (AES-256-GCM)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ManagedAccountSlot.entries.forEach { slot ->
                    val snap = snapshots[slot] ?: SessionHealthSnapshot(
                        slot = slot,
                        state = ManagedSessionState.OWNER_SETUP_REQUIRED,
                        detailHindi = "${slot.labelHindi} अनुमति बाकी है।"
                    )
                    VaultSlotStatusRow(snap = snap)
                }
            }

            if (vaultStatusHindi.isNotBlank()) {
                Text(
                    text = vaultStatusHindi,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            val githubSnap = snapshots[ManagedAccountSlot.GITHUB_OAUTH]
            val githubConnected = githubSnap?.state == ManagedSessionState.ACTIVE ||
                githubSnap?.state == ManagedSessionState.EXPIRING_SOON

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        val wiped = AutonomousSecureSessionManager.clearExpiredSessions(ctx)
                        val restored = AuthorizedGmailService.restoreActiveSessionsFromVault(ctx)
                        val msg = if (wiped > 0) {
                            "$wiped समाप्त सत्र सुरक्षित रूप से हटाए गए।"
                        } else {
                            "सत्र वॉल्ट जाँच पूरी: कोई समाप्त टोकन नहीं मिला।"
                        }
                        vaultStatusHindi = msg
                        onStatusMessage(restored, msg, "Encrypted session audit complete (wiped=$wiped).")
                    },
                    enabled = !isBusy && !localWorking,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("audit_encrypted_sessions_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "Audit encrypted OAuth sessions",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("सत्र स्वास्थ्य जाँचें", maxLines = 1)
                }

                OutlinedButton(
                    onClick = { showGitHubSetup = !showGitHubSetup },
                    enabled = !isBusy && !localWorking,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("github_oauth_device_toggle_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Code,
                        contentDescription = "Toggle GitHub OAuth Device Flow panel",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (githubConnected) "GitHub OAuth जुड़ा" else "GitHub OAuth जोड़ें",
                        maxLines = 1
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (showGitHubSetup) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (showGitHubSetup) "Hide GitHub OAuth setup" else "Show GitHub OAuth setup",
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (githubConnected) {
                    OutlinedButton(
                        onClick = {
                            AutonomousSecureSessionManager.revokeSession(ctx, ManagedAccountSlot.GITHUB_OAUTH)
                            pendingDeviceCode = null
                            pendingUserCode = null
                            pendingVerifyUri = null
                            val msg = "GitHub एन्क्रिप्टेड सत्र सुरक्षित रूप से हटा दिया गया।"
                            vaultStatusHindi = msg
                            onStatusMessage(AuthorizedGmailService.currentSnapshot(), msg, "GitHub encrypted session revoked.")
                        },
                        enabled = !isBusy && !localWorking,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("disconnect_github_oauth_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Disconnect GitHub OAuth session",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("GitHub सत्र हटाएँ", maxLines = 1)
                    }
                }
            }

            AnimatedVisibility(visible = showGitHubSetup) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = "आधिकारिक GitHub Device Flow (पासवर्ड/Client Secret नहीं चाहिए)। केवल अपने GitHub OAuth App का Public Client ID डालें:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = githubClientId,
                        onValueChange = { githubClientId = it.trim() },
                        label = { Text("GitHub Public Client ID") },
                        placeholder = { Text("उदाहरण: Ov23li...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("github_client_id_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val cleanId = githubClientId.trim()
                                if (cleanId.isNotEmpty()) {
                                    runCatching {
                                        EncryptedSecretManager.getInstance(ctx).saveSecret(KEY_GITHUB_OAUTH_PUBLIC_CLIENT_ID, cleanId)
                                    }
                                }
                                localWorking = true
                                scope.launch {
                                    val res = AutonomousSecureSessionManager.startGitHubDeviceFlow(cleanId)
                                    localWorking = false
                                    pendingDeviceCode = res.deviceCode
                                    pendingUserCode = res.userCode
                                    pendingVerifyUri = res.verificationUri
                                    vaultStatusHindi = res.messageHindi
                                    onStatusMessage(AuthorizedGmailService.currentSnapshot(), res.messageHindi, "GitHub device flow: ${res.statusCode}")
                                }
                            },
                            enabled = !isBusy && !localWorking,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("start_github_device_flow_btn")
                        ) {
                            Text(if (localWorking) "प्रतीक्षा करें…" else "GitHub कोड बनाएँ", maxLines = 1)
                        }

                        val safeUri = pendingVerifyUri?.takeIf { it.startsWith("https://github.com/") }
                        val code = pendingUserCode
                        if (!safeUri.isNullOrBlank() && !code.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUri)))
                                    }.onFailure {
                                        vaultStatusHindi = "ब्राउज़र खोलने में समस्या; कृपया $safeUri खोलकर कोड $code डालें।"
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("open_github_verification_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInBrowser,
                                    contentDescription = "Open official GitHub verification page",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("GitHub खोलें ($code)", maxLines = 1)
                            }
                        }

                        val devCode = pendingDeviceCode
                        if (!devCode.isNullOrBlank()) {
                            FilledTonalButton(
                                onClick = {
                                    localWorking = true
                                    scope.launch {
                                        val poll = AutonomousSecureSessionManager.pollGitHubDeviceToken(
                                            context = ctx,
                                            clientId = githubClientId.trim(),
                                            deviceCode = devCode
                                        )
                                        localWorking = false
                                        vaultStatusHindi = poll.messageHindi
                                        if (poll.authorized) {
                                            pendingDeviceCode = null
                                            pendingUserCode = null
                                            pendingVerifyUri = null
                                        }
                                        onStatusMessage(AuthorizedGmailService.currentSnapshot(), poll.messageHindi, "GitHub poll: ${poll.statusCode}")
                                    }
                                },
                                enabled = !isBusy && !localWorking,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("poll_github_device_token_btn")
                            ) {
                                Text("अनुमति जांचें", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultSlotStatusRow(snap: SessionHealthSnapshot) {
    val (bg, fg, label) = when (snap.state) {
        ManagedSessionState.ACTIVE ->
            Triple(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, "सक्रिय")
        ManagedSessionState.EXPIRING_SOON ->
            Triple(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, "शीघ्र समाप्त")
        ManagedSessionState.EXPIRED_REAUTH_REQUIRED ->
            Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, "पुनः अनुमति")
        ManagedSessionState.REVOKED_BY_OWNER ->
            Triple(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant, "हटाया गया")
        ManagedSessionState.OWNER_SETUP_REQUIRED ->
            Triple(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant, "सेटअप बाकी")
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vault_slot_${snap.slot.name.lowercase()}")
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = snap.slot.labelHindi,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = snap.verifiedIdentity ?: snap.slot.expectedIdentity,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(shape = RoundedCornerShape(6.dp), color = bg) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
