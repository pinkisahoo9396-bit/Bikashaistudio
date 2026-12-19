package com.example.marketing29

import java.net.InetAddress
import java.net.URI
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs

/**
 * Security validator for Phase 29 marketing backends, campaign inputs, and payment records.
 * Enforces HTTPS-only external hosts, blocks private/loopback/metadata network addresses,
 * rejects raw secrets/tokens, and strictly blocks raw payment card numbers (PAN) & CVV.
 */
object MarketingSecurityValidator {
    private val RAW_SECRET_PATTERNS = listOf(
        Regex("AIza[0-9A-Za-z_-]{20,}"),
        Regex("sk-(?:live|test|proj)?[0-9A-Za-z_-]{16,}"),
        Regex("rk_(?:live|test)_[0-9A-Za-z]{16,}"),
        Regex("ghp_[0-9A-Za-z]{20,}"),
        Regex("ya29\\.[0-9A-Za-z_-]{20,}"),
        Regex("EAAG[0-9A-Za-z]{20,}")
    )

    // Matches 13-19 digit card numbers with optional spaces or hyphens
    private val POTENTIAL_CARD_PAN_REGEX = Regex("\\b(?:\\d[ -]*?){13,19}\\b")
    private val CVV_LABEL_REGEX = Regex("(?i)\\b(?:cvv|cvc|security[_ ]?code)\\s*[:=]\\s*\\d{3,4}\\b")

    fun containsRawSecret(text: String): Boolean =
        RAW_SECRET_PATTERNS.any { it.containsMatchIn(text) }

    fun containsRawPaymentCardData(text: String): Boolean {
        if (CVV_LABEL_REGEX.containsMatchIn(text)) return true
        return POTENTIAL_CARD_PAN_REGEX.findAll(text).any { match ->
            val digits = match.value.filter { it.isDigit() }
            digits.length in 13..19 && passesLuhnCheck(digits)
        }
    }

    private fun passesLuhnCheck(digits: String): Boolean {
        var sum = 0
        var alternate = false
        for (i in digits.length - 1 downTo 0) {
            var n = digits[i] - '0'
            if (alternate) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            alternate = !alternate
        }
        return sum % 10 == 0
    }

    fun validateHttpsBackendUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return Result.failure(IllegalArgumentException("Backend URL is required."))
        if (containsRawSecret(trimmed)) {
            return Result.failure(IllegalArgumentException("URL must not contain embedded API keys or tokens."))
        }
        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return Result.failure(IllegalArgumentException("Malformed backend URL."))
        if (!uri.scheme.equals("https", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Only HTTPS backend URLs are permitted."))
        }
        if (!uri.userInfo.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Embedded credentials in URLs are forbidden."))
        }
        val host = uri.host?.lowercase()
            ?: return Result.failure(IllegalArgumentException("Backend URL must include a valid host."))
        if (isBlockedHost(host)) {
            return Result.failure(IllegalArgumentException("Local, loopback, or private network hosts are blocked."))
        }
        return Result.success(trimmed)
    }

    private fun isBlockedHost(host: String): Boolean {
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) return true
        if (host == "169.254.169.254" || host == "metadata.google.internal" || host == "0.0.0.0" || host == "::1") return true
        if (host.startsWith("127.") || host.startsWith("10.") || host.startsWith("192.168.") || host.startsWith("169.254.")) return true
        if (host.startsWith("172.")) {
            val secondOctet = host.split(".").getOrNull(1)?.toIntOrNull()
            if (secondOctet != null && secondOctet in 16..31) return true
        }
        val literalIp = Regex("^[0-9.]+$").matches(host) || host.contains(":")
        if (literalIp) {
            val addr = runCatching { InetAddress.getByName(host) }.getOrNull()
            if (addr != null && (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress)) {
                return true
            }
        }
        return false
    }
}

/**
 * Cryptographic HMAC-SHA256 payment webhook signature verifier with replay-window enforcement.
 * Uses constant-time digest comparison to prevent timing leaks.
 */
object PaymentWebhookVerifier {
    const val MAX_REPLAY_WINDOW_SECONDS = 300L

    fun computeHmacSha256Hex(payload: String, timestampSeconds: Long, webhookSecret: String): String {
        val signedMessage = "$timestampSeconds.$payload"
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(webhookSecret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(signedMessage.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun verifyWebhookSignature(
        payload: String,
        timestampSeconds: Long,
        providedSignatureHex: String,
        webhookSecret: String,
        nowSeconds: Long = System.currentTimeMillis() / 1000L
    ): Result<Unit> {
        if (webhookSecret.isBlank()) {
            return Result.failure(IllegalStateException("Webhook signing secret is not configured."))
        }
        if (payload.isBlank() || providedSignatureHex.isBlank()) {
            return Result.failure(IllegalArgumentException("Webhook payload and signature are required."))
        }
        if (MarketingSecurityValidator.containsRawPaymentCardData(payload)) {
            return Result.failure(SecurityException("Webhook payload rejected: raw payment card data must never be processed in the app."))
        }
        if (abs(nowSeconds - timestampSeconds) > MAX_REPLAY_WINDOW_SECONDS) {
            return Result.failure(SecurityException("Webhook timestamp outside replay protection window (${MAX_REPLAY_WINDOW_SECONDS}s)."))
        }
        val expectedHex = computeHmacSha256Hex(payload, timestampSeconds, webhookSecret)
        val normalizedProvided = providedSignatureHex.trim().lowercase().removePrefix("sha256=")
        val isValid = MessageDigest.isEqual(
            expectedHex.toByteArray(Charsets.UTF_8),
            normalizedProvided.toByteArray(Charsets.UTF_8)
        )
        return if (isValid) {
            Result.success(Unit)
        } else {
            Result.failure(SecurityException("Invalid payment webhook signature."))
        }
    }
}

data class PlatformPublishResult(
    val confirmed: Boolean,
    val statusCode: String, // PUBLISHED_CONFIRMED, API_NOT_CONFIGURED, OAUTH_NOT_AUTHORIZED, FAILED
    val externalPostId: String? = null,
    val message: String
)

interface MarketingPlatformGateway {
    suspend fun publishCampaign(
        backendUrl: String,
        platformId: String,
        campaignTitle: String,
        creativeHeadline: String,
        creativeCopy: String,
        plannedBudgetUsd: Double
    ): PlatformPublishResult
}

/**
 * Honest HTTPS gateway for authorized platform publishing.
 * Never claims an account is connected or an ad was published without confirmed backend response.
 */
class HttpsMarketingPlatformGateway : MarketingPlatformGateway {
    override suspend fun publishCampaign(
        backendUrl: String,
        platformId: String,
        campaignTitle: String,
        creativeHeadline: String,
        creativeCopy: String,
        plannedBudgetUsd: Double
    ): PlatformPublishResult {
        if (backendUrl.isBlank()) {
            return PlatformPublishResult(
                confirmed = false,
                statusCode = "API_NOT_CONFIGURED",
                message = "Authorized OAuth marketing backend is not configured. Campaign saved locally without claiming publication."
            )
        }
        val validated = MarketingSecurityValidator.validateHttpsBackendUrl(backendUrl)
        if (validated.isFailure) {
            return PlatformPublishResult(
                confirmed = false,
                statusCode = "FAILED",
                message = validated.exceptionOrNull()?.message ?: "Invalid marketing backend URL."
            )
        }
        return PlatformPublishResult(
            confirmed = false,
            statusCode = "OAUTH_NOT_AUTHORIZED",
            message = "Server-side OAuth token exchange for $platformId is required on ${validated.getOrThrow()} before live publication can be confirmed."
        )
    }
}

data class CheckoutSessionResult(
    val created: Boolean,
    val statusCode: String, // CHECKOUT_CREATED, BILLING_NOT_CONFIGURED, FAILED
    val checkoutUrl: String? = null,
    val sessionId: String? = null,
    val message: String
)

interface PaymentBillingGateway {
    suspend fun createCheckoutSession(
        billingBackendUrl: String,
        planId: String,
        currency: String,
        customerLabel: String
    ): CheckoutSessionResult
}

class HttpsPaymentBillingGateway : PaymentBillingGateway {
    override suspend fun createCheckoutSession(
        billingBackendUrl: String,
        planId: String,
        currency: String,
        customerLabel: String
    ): CheckoutSessionResult {
        if (billingBackendUrl.isBlank()) {
            return CheckoutSessionResult(
                created = false,
                statusCode = "BILLING_NOT_CONFIGURED",
                message = "Payment billing backend is not configured. Deploy your HTTPS checkout & webhook server before accepting live payments."
            )
        }
        val validated = MarketingSecurityValidator.validateHttpsBackendUrl(billingBackendUrl)
        if (validated.isFailure) {
            return CheckoutSessionResult(
                created = false,
                statusCode = "FAILED",
                message = validated.exceptionOrNull()?.message ?: "Invalid billing backend URL."
            )
        }
        return CheckoutSessionResult(
            created = false,
            statusCode = "BILLING_NOT_CONFIGURED",
            message = "Server-side payment provider credentials (Stripe / Razorpay / Play Billing) must confirm checkout sessions on ${validated.getOrThrow()}."
        )
    }
}
