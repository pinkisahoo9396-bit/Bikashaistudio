package com.example.finance47

import android.util.Base64
import com.example.operations34.Phase34SecurityGuard
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs

/**
 * Phases 46–47 Cryptographic Security & Sandbox Payment Webhook Verifier:
 * - Strictly rejects banking passwords, OTPs, UPI PINs, debit/card PINs, CVVs, netbanking logins, and raw API keys.
 * - Verifies Razorpay HMAC-SHA256 hex signatures and Cashfree HMAC-SHA256 Base64 signatures with 5-minute replay protection.
 * - Never embeds or persists any live payment secret keys in Android source code or Room/Firestore.
 */
object Phase47PaymentSecurityGuard {

    private val PROHIBITED_BANKING_PATTERNS = listOf(
        Regex("\\b(?:upi[\\s_-]*pin|atm[\\s_-]*pin|debit[\\s_-]*pin|card[\\s_-]*pin|mpin)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(?:netbanking[\\s_-]*password|bank[\\s_-]*password|login[\\s_-]*password|transaction[\\s_-]*password)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(?:otp[\\s:=]+[0-9]{4,8}|cvv[\\s:=]+[0-9]{3,4}|pin[\\s:=]+[0-9]{4,8})\\b", RegexOption.IGNORE_CASE),
        Regex("cfsk_(?:ma|test|prod)_[0-9A-Za-z_]{10,}")
    )

    fun containsProhibitedBankingOrPaymentSecret(input: String): Boolean {
        if (input.isBlank()) return false
        if (Phase34SecurityGuard.containsProhibitedSecretOrToken(input)) return true
        return PROHIBITED_BANKING_PATTERNS.any { it.containsMatchIn(input) }
    }

    fun requireNoBankingCredentials(vararg inputs: String): Result<Unit> {
        for (value in inputs) {
            if (containsProhibitedBankingOrPaymentSecret(value)) {
                return Result.failure(
                    SecurityException(
                        "SECURITY BLOCK: BIKASH AI STUDIO never accepts or stores banking passwords, UPI PINs, OTPs, card PINs, CVVs, or raw payment secrets."
                    )
                )
            }
        }
        return Result.success(Unit)
    }

    fun computeRazorpaySignatureHex(rawPayload: String, secret: String): String =
        Phase34SecurityGuard.computeRazorpayHmacHex(rawPayload, secret)

    fun computeCashfreeSignatureBase64(timestampSeconds: Long, rawPayload: String, secret: String): String {
        val signedMessage = "$timestampSeconds$rawPayload"
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
        val digest = mac.doFinal(signedMessage.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(digest, Base64.NO_WRAP)
    }

    fun verifySandboxWebhookSignature(
        gatewayId: String,
        rawPayload: String,
        timestampSeconds: Long,
        providedSignature: String,
        ephemeralTestSecret: String,
        nowSeconds: Long = System.currentTimeMillis() / 1000L
    ): Result<Unit> {
        requireNoBankingCredentials(rawPayload).onFailure { return Result.failure(it) }
        if (ephemeralTestSecret.isBlank() || providedSignature.isBlank()) {
            return Result.failure(SecurityException("Webhook signature and server-side verification secret are required."))
        }
        if (abs(nowSeconds - timestampSeconds) > 300L) {
            return Result.failure(SecurityException("Webhook timestamp outside 5-minute replay protection window."))
        }
        val normalizedGateway = gatewayId.lowercase()
        val ok = when (normalizedGateway) {
            "razorpay" -> {
                val expected = computeRazorpaySignatureHex(rawPayload, ephemeralTestSecret)
                MessageDigest.isEqual(
                    expected.lowercase().toByteArray(StandardCharsets.UTF_8),
                    providedSignature.trim().lowercase().toByteArray(StandardCharsets.UTF_8)
                )
            }
            "cashfree" -> {
                val expected = computeCashfreeSignatureBase64(timestampSeconds, rawPayload, ephemeralTestSecret)
                MessageDigest.isEqual(
                    expected.toByteArray(StandardCharsets.UTF_8),
                    providedSignature.trim().toByteArray(StandardCharsets.UTF_8)
                )
            }
            else -> {
                val expected = computeRazorpaySignatureHex("$timestampSeconds.$rawPayload", ephemeralTestSecret)
                MessageDigest.isEqual(
                    expected.lowercase().toByteArray(StandardCharsets.UTF_8),
                    providedSignature.trim().lowercase().toByteArray(StandardCharsets.UTF_8)
                )
            }
        }
        return if (ok) {
            Result.success(Unit)
        } else {
            Result.failure(SecurityException("Invalid HMAC-SHA256 webhook signature for $gatewayId."))
        }
    }
}
