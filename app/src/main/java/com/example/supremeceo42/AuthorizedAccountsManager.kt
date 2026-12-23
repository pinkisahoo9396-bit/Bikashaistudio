package com.example.supremeceo42

import android.content.Context
import com.example.data.local.CinemaAppDatabase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class StudioAccountRole(val labelHindi: String) {
    OWNER("मालिक खाता (Owner)"),
    PARTNERSHIP("पार्टनरशिप खाता (Business)")
}

data class AccountConnectionStatus(
    val role: StudioAccountRole,
    val expectedEmail: String,
    val activeEmail: String?,
    val status: String, // CONNECTED_OAUTH, NOT_CONNECTED, MISMATCH_ACCOUNT, REVOKED, OWNER_SETUP_REQUIRED
    val permissionsSummary: String,
    val detailHindi: String
)

data class DualAccountAuditSnapshot(
    val ownerAccount: AccountConnectionStatus,
    val partnershipAccount: AccountConnectionStatus,
    val passwordOrOtpRequested: Boolean = false,
    val bindingActionsRequireOwnerApproval: Boolean = true
)

data class EmailDispatchDecision(
    val allowed: Boolean,
    val requiresOwnerApproval: Boolean,
    val senderAccount: String,
    val reason: String
)

/**
 * Enforces strict separation between the Owner account (pinkisahoo9396@gmail.com)
 * and the Partnership business account (partnership.bikashaistudio@gmail.com).
 *
 * Guarantees:
 * - Zero fake logins (reads only genuine FirebaseAuth / Credential Manager session).
 * - Never collects passwords or OTPs inside the app.
 * - Blocks contracts, financial commitments, and legally binding emails unless ownerApproved=true.
 */
object AuthorizedAccountsManager {
    const val OWNER_EMAIL = "pinkisahoo9396@gmail.com"
    const val PARTNERSHIP_EMAIL = "partnership.bikashaistudio@gmail.com"

    private val BINDING_KEYWORDS = listOf(
        "contract", "agreement", "signature", "sign here", "legally binding",
        "equity", "investment", "invoice", "payment", "purchase order",
        "wire transfer", "bank account", "settlement", "nda", "memorandum of understanding",
        "अनुबंध", "समझौता", "हस्ताक्षर", "भुगतान", "निवेश"
    )

    suspend fun inspectAccounts(
        context: Context,
        database: CinemaAppDatabase
    ): DualAccountAuditSnapshot = withContext(Dispatchers.IO) {
        val currentFirebaseEmail = runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseAuth.getInstance().currentUser?.email?.trim()?.lowercase()
            } else {
                null
            }
        }.getOrNull()

        val gmailSnap = AuthorizedGmailService.currentSnapshot()
        val ownerGmailReady = AuthorizedGmailService.isOwnerSessionAuthorized()
        val partnerGmailReady = AuthorizedGmailService.isPartnershipSessionAuthorized()

        val ownerStatus = when {
            ownerGmailReady -> AccountConnectionStatus(
                role = StudioAccountRole.OWNER,
                expectedEmail = OWNER_EMAIL,
                activeEmail = gmailSnap.authorizedEmail,
                status = "CONNECTED_GMAIL_OAUTH",
                permissionsSummary = "Approvals, verified Gmail owner progress reports, security & release gates",
                detailHindi = "मालिक का Google खाता और Gmail OAuth अनुमति सक्रिय है।"
            )
            currentFirebaseEmail == null -> AccountConnectionStatus(
                role = StudioAccountRole.OWNER,
                expectedEmail = OWNER_EMAIL,
                activeEmail = null,
                status = "NOT_CONNECTED",
                permissionsSummary = "Approvals, owner progress reports, security & release gates",
                detailHindi = "Google OAuth साइन-इन और Gmail अनुमति लंबित है (कोई नकली लॉगिन नहीं)।"
            )
            currentFirebaseEmail.equals(OWNER_EMAIL, ignoreCase = true) -> AccountConnectionStatus(
                role = StudioAccountRole.OWNER,
                expectedEmail = OWNER_EMAIL,
                activeEmail = currentFirebaseEmail,
                status = "CONNECTED_OAUTH",
                permissionsSummary = "Approvals, security & release gates (Gmail send consent pending)",
                detailHindi = "मालिक का Google खाता जुड़ा है। रिपोर्ट भेजने के लिए 'Gmail जोड़ें (OAuth)' पूरा करें।"
            )
            else -> AccountConnectionStatus(
                role = StudioAccountRole.OWNER,
                expectedEmail = OWNER_EMAIL,
                activeEmail = currentFirebaseEmail,
                status = "MISMATCH_ACCOUNT",
                permissionsSummary = "Restricted: owner actions require $OWNER_EMAIL",
                detailHindi = "अन्य Google खाता जुड़ा है; मालिक अनुमति के लिए $OWNER_EMAIL से साइन-इन करें।"
            )
        }

        val pConfig = runCatching { database.partnershipAgentConfigDao().getConfig() }.getOrNull()
        val configuredBizEmail = pConfig?.authorizedBusinessEmail?.trim()?.lowercase().orEmpty()
        val oauthState = pConfig?.gmailOAuthStatus ?: "NOT_CONNECTED"
        val backendUrl = pConfig?.trustedEmailBackendUrl.orEmpty()

        val partnershipStatus = when {
            partnerGmailReady -> AccountConnectionStatus(
                role = StudioAccountRole.PARTNERSHIP,
                expectedEmail = PARTNERSHIP_EMAIL,
                activeEmail = gmailSnap.partnershipAuthorizedEmail ?: PARTNERSHIP_EMAIL,
                status = "CONNECTED_GMAIL_OAUTH",
                permissionsSummary = "Business outreach & follow-ups (binding/financial blocked without owner approval)",
                detailHindi = "पार्टनरशिप Gmail OAuth सक्रिय है (अनुबंध/भुगतान के लिए मालिक स्वीकृति अनिवार्य)।"
            )
            pConfig == null -> AccountConnectionStatus(
                role = StudioAccountRole.PARTNERSHIP,
                expectedEmail = PARTNERSHIP_EMAIL,
                activeEmail = null,
                status = "OWNER_SETUP_REQUIRED",
                permissionsSummary = "Business outreach & non-binding correspondence only",
                detailHindi = "पार्टनरशिप कॉन्फ़िगरेशन प्रारंभ नहीं हुआ है।"
            )
            pConfig.isEmailAccessRevoked || oauthState == "REVOKED" -> AccountConnectionStatus(
                role = StudioAccountRole.PARTNERSHIP,
                expectedEmail = PARTNERSHIP_EMAIL,
                activeEmail = null,
                status = "REVOKED",
                permissionsSummary = "Email access revoked by owner",
                detailHindi = "मालिक द्वारा पार्टनरशिप ईमेल अनुमति हटाई गई है।"
            )
            oauthState == "OAUTH_BACKEND_CONFIGURED" && backendUrl.startsWith("https://") &&
                configuredBizEmail.equals(PARTNERSHIP_EMAIL, ignoreCase = true) -> AccountConnectionStatus(
                role = StudioAccountRole.PARTNERSHIP,
                expectedEmail = PARTNERSHIP_EMAIL,
                activeEmail = configuredBizEmail,
                status = "CONNECTED_OAUTH",
                permissionsSummary = "Business outreach & follow-ups (binding/financial blocked without owner approval)",
                detailHindi = "पार्टनरशिप Gmail OAuth सुरक्षित HTTPS बैकएंड से जुड़ा है।"
            )
            configuredBizEmail.isNotBlank() && !configuredBizEmail.equals(PARTNERSHIP_EMAIL, ignoreCase = true) -> AccountConnectionStatus(
                role = StudioAccountRole.PARTNERSHIP,
                expectedEmail = PARTNERSHIP_EMAIL,
                activeEmail = configuredBizEmail,
                status = "MISMATCH_ACCOUNT",
                permissionsSummary = "Restricted: partnership mail must use $PARTNERSHIP_EMAIL",
                detailHindi = "अलग ईमेल कॉन्फ़िगर है; कृपया केवल $PARTNERSHIP_EMAIL का उपयोग करें।"
            )
            else -> AccountConnectionStatus(
                role = StudioAccountRole.PARTNERSHIP,
                expectedEmail = PARTNERSHIP_EMAIL,
                activeEmail = configuredBizEmail.ifBlank { null },
                status = "OWNER_SETUP_REQUIRED",
                permissionsSummary = "Business outreach & follow-ups (requires separate OAuth authorization)",
                detailHindi = "पार्टनरशिप Gmail OAuth अनुमति अभी बाकी है (पासवर्ड/OTP कभी नहीं माँगा जाता)।"
            )
        }

        DualAccountAuditSnapshot(
            ownerAccount = ownerStatus,
            partnershipAccount = partnershipStatus
        )
    }

    /**
     * Pure policy guard ensuring owner reports and partnership outreach never mix accounts
     * and never send contracts, financial commitments, or legally binding messages without owner approval.
     */
    fun evaluateEmailDispatchPermission(
        senderRole: StudioAccountRole,
        recipientEmail: String,
        subject: String,
        body: String,
        isExplicitlyBindingOrFinancial: Boolean = false,
        ownerApproved: Boolean = false,
        partnershipOAuthConnected: Boolean = false,
        ownerOAuthConnected: Boolean = false
    ): EmailDispatchDecision {
        val cleanRecipient = recipientEmail.trim().lowercase()
        val senderEmail = if (senderRole == StudioAccountRole.OWNER) OWNER_EMAIL else PARTNERSHIP_EMAIL

        if (cleanRecipient.isBlank() || !cleanRecipient.contains("@") || cleanRecipient.contains(" ")) {
            return EmailDispatchDecision(false, false, senderEmail, "Invalid recipient email address.")
        }

        if (senderRole == StudioAccountRole.OWNER) {
            if (!ownerOAuthConnected) {
                return EmailDispatchDecision(false, false, senderEmail, "Owner Google OAuth is not connected.")
            }
            if (!cleanRecipient.equals(OWNER_EMAIL, ignoreCase = true)) {
                return EmailDispatchDecision(
                    allowed = false,
                    requiresOwnerApproval = true,
                    senderAccount = senderEmail,
                    reason = "Owner account sends automated progress reports strictly to $OWNER_EMAIL."
                )
            }
            return EmailDispatchDecision(true, false, senderEmail, "Authorized owner progress report.")
        }

        // Partnership role checks: enforce owner approval policy BEFORE session check
        val combined = "${subject.lowercase()} ${body.lowercase()}"
        val containsBindingTerm = isExplicitlyBindingOrFinancial || BINDING_KEYWORDS.any { combined.contains(it) }
        if (containsBindingTerm && !ownerApproved) {
            return EmailDispatchDecision(
                allowed = false,
                requiresOwnerApproval = true,
                senderAccount = senderEmail,
                reason = "Contracts, financial commitments, and legally binding messages require explicit owner approval."
            )
        }
        if (!partnershipOAuthConnected) {
            return EmailDispatchDecision(false, false, senderEmail, "Partnership Gmail OAuth is not connected.")
        }
        return EmailDispatchDecision(true, false, senderEmail, "Authorized non-binding partnership correspondence.")
    }
}
