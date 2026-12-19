package com.example.billing

import android.content.Context
import android.content.SharedPreferences
import com.example.data.models.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * SubscriptionCreditManager
 * Manages client & local persistence of:
 * - 4 Subscription Tiers (FREE, CREATOR, PROFESSIONAL, STUDIO)
 * - Transparent billing disclosure (no unverified Play Billing server webhook)
 * - Per-user credit balance, reserved credits, atomic deductions, and refunds for failed jobs
 * - Credit transaction audit history
 */
class SubscriptionCreditManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("bikash_cinema_billing_prefs", Context.MODE_PRIVATE)

    @Volatile
    private var activeUserId: String = "user_default_creator"

    val isBillingBackendConfigured: Boolean = false
    val billingDisclosure: String =
        "Local device credit ledger active. Google Play Billing server purchase verification & cloud payment webhooks are NOT configured."

    private val _subscriptionDetails = MutableStateFlow(loadSubscription(activeUserId))
    val subscriptionDetails: StateFlow<UserSubscriptionDetails> = _subscriptionDetails.asStateFlow()

    private val _creditAccount = MutableStateFlow(loadCreditAccount(activeUserId))
    val creditAccount: StateFlow<CreditAccount> = _creditAccount.asStateFlow()

    private val _reservedCredits = MutableStateFlow(loadReservedCredits(activeUserId))
    val reservedCredits: StateFlow<Int> = _reservedCredits.asStateFlow()

    private val _billingError = MutableStateFlow<String?>(null)
    val billingError: StateFlow<String?> = _billingError.asStateFlow()

    private fun keyPrefix(userId: String): String =
        if (userId == "user_default_creator" || userId.isBlank()) "" else "u_${userId}_"

    @Synchronized
    fun setActiveUser(userId: String?) {
        val normalized = userId?.takeIf { it.isNotBlank() } ?: "user_default_creator"
        if (normalized != activeUserId) {
            activeUserId = normalized
            _subscriptionDetails.value = loadSubscription(normalized)
            _creditAccount.value = loadCreditAccount(normalized)
            _reservedCredits.value = loadReservedCredits(normalized)
            _billingError.value = null
        }
    }

    fun getActiveUserId(): String = activeUserId

    private fun loadReservedCredits(userId: String): Int {
        return prefs.getInt("${keyPrefix(userId)}credit_reserved", 0).coerceAtLeast(0)
    }

    private fun loadSubscription(userId: String): UserSubscriptionDetails {
        val p = keyPrefix(userId)
        val tierId = prefs.getString("${p}sub_tier", SubscriptionTier.FREE.tierId) ?: SubscriptionTier.FREE.tierId
        val statusStr = prefs.getString("${p}sub_status", SubscriptionStatus.ACTIVE.name) ?: SubscriptionStatus.ACTIVE.name
        val periodStr = prefs.getString("${p}sub_period", BillingPeriod.MONTHLY.name) ?: BillingPeriod.MONTHLY.name
        val startMs = prefs.getLong("${p}sub_start_ms", System.currentTimeMillis())
        val endMs = prefs.getLong("${p}sub_end_ms", System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000)
        val autoRenew = prefs.getBoolean("${p}sub_autorenew", true)

        val tier = SubscriptionTier.fromId(tierId)
        val status = try { SubscriptionStatus.valueOf(statusStr) } catch (_: Exception) { SubscriptionStatus.ACTIVE }
        val period = try { BillingPeriod.valueOf(periodStr) } catch (_: Exception) { BillingPeriod.MONTHLY }

        return UserSubscriptionDetails(
            userId = userId,
            tier = tier,
            status = status,
            billingPeriod = period,
            autoRenew = autoRenew,
            currentPeriodStartEpochMs = startMs,
            currentPeriodEndEpochMs = endMs
        )
    }

    private fun loadCreditAccount(userId: String): CreditAccount {
        val p = keyPrefix(userId)
        val balance = prefs.getInt("${p}credit_balance", 100)
        val earned = prefs.getInt("${p}credit_earned", 100)
        val deducted = prefs.getInt("${p}credit_deducted", 0)
        val refunded = prefs.getInt("${p}credit_refunded", 0)

        val initialTx = CreditTransaction(
            transactionId = "tx_welcome_grant",
            timestamp = System.currentTimeMillis(),
            amount = 100,
            balanceAfter = balance,
            type = CreditTransactionType.MONTHLY_TIER_GRANT,
            description = "Initial Local Studio Credits ($userId)"
        )

        return CreditAccount(
            userId = userId,
            balance = balance,
            totalEarnedOrPurchased = earned,
            totalDeducted = deducted,
            totalRefunded = refunded,
            recentTransactions = listOf(initialTx)
        )
    }

    /**
     * Spendable balance excludes already-reserved credits held for in-flight jobs.
     */
    fun getSpendableBalance(): Int {
        return (_creditAccount.value.balance - _reservedCredits.value).coerceAtLeast(0)
    }

    /**
     * Reserves credits for a confirmed operation before execution starts.
     */
    @Synchronized
    fun reserveCredits(
        amount: Int,
        description: String,
        relatedJobId: String,
        userConfirmed: Boolean
    ): Boolean {
        if (!userConfirmed) {
            _billingError.value = "Explicit user approval is required before reserving $amount credits for $description."
            return false
        }
        require(amount >= 0) { "Reservation amount must be non-negative" }
        val spendable = getSpendableBalance()
        if (spendable < amount) {
            _billingError.value = "Insufficient unreserved credits ($amount required, $spendable available)."
            return false
        }
        val newReserved = _reservedCredits.value + amount
        _reservedCredits.value = newReserved
        prefs.edit().putInt("${keyPrefix(activeUserId)}credit_reserved", newReserved).apply()
        return true
    }

    /**
     * Finalizes a previously reserved credit hold once the job finishes successfully.
     */
    @Synchronized
    fun commitReservedCredits(
        amount: Int,
        type: CreditTransactionType,
        description: String,
        relatedJobId: String
    ): Boolean {
        val releaseAmt = amount.coerceAtMost(_reservedCredits.value)
        val remainingReserved = (_reservedCredits.value - releaseAmt).coerceAtLeast(0)
        _reservedCredits.value = remainingReserved
        prefs.edit().putInt("${keyPrefix(activeUserId)}credit_reserved", remainingReserved).apply()
        return deductCredits(
            amount = amount,
            type = type,
            description = description,
            relatedJobId = relatedJobId
        )
    }

    /**
     * Releases reserved credits without charging if a job is cancelled or fails before commit.
     */
    @Synchronized
    fun releaseReservedCredits(amount: Int, reason: String) {
        val released = amount.coerceAtMost(_reservedCredits.value)
        val remainingReserved = (_reservedCredits.value - released).coerceAtLeast(0)
        _reservedCredits.value = remainingReserved
        prefs.edit().putInt("${keyPrefix(activeUserId)}credit_reserved", remainingReserved).apply()
    }

    @Synchronized
    fun deductCredits(
        amount: Int,
        type: CreditTransactionType,
        description: String,
        relatedJobId: String? = null
    ): Boolean {
        require(amount >= 0) { "Deduction amount must be non-negative" }
        val current = _creditAccount.value
        val spendable = (current.balance - _reservedCredits.value).coerceAtLeast(0)
        if (spendable < amount) {
            _billingError.value = "Insufficient AI credits ($amount required, $spendable available)"
            return false
        }

        val p = keyPrefix(activeUserId)
        val newBalance = current.balance - amount
        val newDeducted = current.totalDeducted + amount
        val tx = CreditTransaction(
            transactionId = "tx_" + UUID.randomUUID().toString().take(8),
            timestamp = System.currentTimeMillis(),
            amount = -amount,
            balanceAfter = newBalance,
            type = type,
            description = description,
            relatedJobOrEngineId = relatedJobId
        )

        val updated = current.copy(
            balance = newBalance,
            totalDeducted = newDeducted,
            recentTransactions = (listOf(tx) + current.recentTransactions).take(50)
        )

        _creditAccount.value = updated
        prefs.edit()
            .putInt("${p}credit_balance", newBalance)
            .putInt("${p}credit_deducted", newDeducted)
            .apply()
        return true
    }

    @Synchronized
    fun refundCredits(
        amount: Int,
        description: String,
        failedJobId: String? = null
    ) {
        require(amount > 0) { "Refund amount must be positive" }
        val p = keyPrefix(activeUserId)
        val current = _creditAccount.value
        val newBalance = current.balance + amount
        val newRefunded = current.totalRefunded + amount
        val tx = CreditTransaction(
            transactionId = "ref_" + UUID.randomUUID().toString().take(8),
            timestamp = System.currentTimeMillis(),
            amount = amount,
            balanceAfter = newBalance,
            type = CreditTransactionType.FAILED_JOB_REFUND,
            description = description,
            relatedJobOrEngineId = failedJobId
        )

        val updated = current.copy(
            balance = newBalance,
            totalRefunded = newRefunded,
            recentTransactions = (listOf(tx) + current.recentTransactions).take(50)
        )

        _creditAccount.value = updated
        prefs.edit()
            .putInt("${p}credit_balance", newBalance)
            .putInt("${p}credit_refunded", newRefunded)
            .apply()
    }

    @Synchronized
    fun addPurchasedCredits(
        amount: Int,
        description: String
    ) {
        val p = keyPrefix(activeUserId)
        val current = _creditAccount.value
        val newBalance = current.balance + amount
        val newEarned = current.totalEarnedOrPurchased + amount
        val tx = CreditTransaction(
            transactionId = "pur_" + UUID.randomUUID().toString().take(8),
            timestamp = System.currentTimeMillis(),
            amount = amount,
            balanceAfter = newBalance,
            type = CreditTransactionType.PURCHASED_CREDITS,
            description = description
        )

        val updated = current.copy(
            balance = newBalance,
            totalEarnedOrPurchased = newEarned,
            recentTransactions = (listOf(tx) + current.recentTransactions).take(50)
        )

        _creditAccount.value = updated
        prefs.edit()
            .putInt("${p}credit_balance", newBalance)
            .putInt("${p}credit_earned", newEarned)
            .apply()
    }

    @Synchronized
    fun adminAdjustCredits(newBalance: Int, reason: String) {
        val p = keyPrefix(activeUserId)
        val current = _creditAccount.value
        val delta = newBalance - current.balance
        val tx = CreditTransaction(
            transactionId = "adm_" + UUID.randomUUID().toString().take(8),
            timestamp = System.currentTimeMillis(),
            amount = delta,
            balanceAfter = newBalance,
            type = CreditTransactionType.ADMIN_MANUAL_ADJUSTMENT,
            description = "Admin Override: $reason"
        )
        val updated = current.copy(
            balance = newBalance,
            recentTransactions = (listOf(tx) + current.recentTransactions).take(50)
        )
        _creditAccount.value = updated
        prefs.edit().putInt("${p}credit_balance", newBalance).apply()
    }

    @Synchronized
    fun upgradeOrDowngradeTier(
        newTier: SubscriptionTier,
        billingPeriod: BillingPeriod
    ) {
        val p = keyPrefix(activeUserId)
        val current = _subscriptionDetails.value
        val durationDays = if (billingPeriod == BillingPeriod.ANNUAL) 365L else 30L
        val updated = current.copy(
            tier = newTier,
            status = SubscriptionStatus.ACTIVE,
            billingPeriod = billingPeriod,
            autoRenew = true,
            currentPeriodStartEpochMs = System.currentTimeMillis(),
            currentPeriodEndEpochMs = System.currentTimeMillis() + durationDays * 24 * 60 * 60 * 1000,
            lastTransactionId = "sub_local_" + UUID.randomUUID().toString().take(10)
        )

        _subscriptionDetails.value = updated
        prefs.edit()
            .putString("${p}sub_tier", newTier.tierId)
            .putString("${p}sub_status", SubscriptionStatus.ACTIVE.name)
            .putString("${p}sub_period", billingPeriod.name)
            .putLong("${p}sub_start_ms", updated.currentPeriodStartEpochMs)
            .putLong("${p}sub_end_ms", updated.currentPeriodEndEpochMs)
            .putBoolean("${p}sub_autorenew", true)
            .apply()

        addPurchasedCredits(
            amount = newTier.monthlyCredits,
            description = "Local Tier Allowance (${newTier.title} — unbilled preview)"
        )
    }

    @Synchronized
    fun cancelSubscription() {
        val p = keyPrefix(activeUserId)
        val current = _subscriptionDetails.value
        val updated = current.copy(
            autoRenew = false,
            status = SubscriptionStatus.CANCELED
        )
        _subscriptionDetails.value = updated
        prefs.edit()
            .putBoolean("${p}sub_autorenew", false)
            .putString("${p}sub_status", SubscriptionStatus.CANCELED.name)
            .apply()
    }

    fun clearError() {
        _billingError.value = null
    }
}
