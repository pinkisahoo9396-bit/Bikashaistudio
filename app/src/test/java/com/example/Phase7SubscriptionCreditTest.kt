package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.billing.SubscriptionCreditManager
import com.example.data.models.BillingPeriod
import com.example.data.models.CreditTransactionType
import com.example.data.models.SubscriptionStatus
import com.example.data.models.SubscriptionTier
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase7SubscriptionCreditTest {

    private lateinit var context: Context
    private lateinit var manager: SubscriptionCreditManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        // Clear preferences for isolation
        context.getSharedPreferences("bikash_cinema_billing_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        manager = SubscriptionCreditManager(context)
    }

    @Test
    fun testDefaultSubscriptionIsFreeTier() {
        val details = manager.subscriptionDetails.value
        assertEquals(SubscriptionTier.FREE, details.tier)
        assertEquals(SubscriptionStatus.ACTIVE, details.status)
        assertEquals(BillingPeriod.MONTHLY, details.billingPeriod)
        assertEquals(100, details.tier.monthlyCredits)
    }

    @Test
    fun testInitialCreditBalanceIs100() {
        val account = manager.creditAccount.value
        assertEquals(100, account.balance)
        assertFalse(account.recentTransactions.isEmpty())
    }

    @Test
    fun testDeductCreditsSuccessAndInsufficientBalance() {
        // Deduct 40 credits for AI script generation
        val success = manager.deductCredits(
            amount = 40,
            type = CreditTransactionType.AI_SCRIPT_GENERATION,
            description = "Mayaavi Scene 1 Script"
        )
        assertTrue(success)
        assertEquals(60, manager.creditAccount.value.balance)
        assertEquals(40, manager.creditAccount.value.totalDeducted)

        // Attempt to deduct 70 (exceeding available 60)
        val fail = manager.deductCredits(
            amount = 70,
            type = CreditTransactionType.AI_VIDEO_GENERATION,
            description = "Mayaavi 4K Scene Render"
        )
        assertFalse(fail)
        assertEquals(60, manager.creditAccount.value.balance)
        assertNotNull(manager.billingError.value)
    }

    @Test
    fun testRefundCreditsForFailedJob() {
        manager.deductCredits(50, CreditTransactionType.AI_VIDEO_GENERATION, "Video Render Job #101")
        assertEquals(50, manager.creditAccount.value.balance)

        // Refund the 50 credits
        manager.refundCredits(50, "Job #101 GPU Out of Memory", "job_101")
        assertEquals(100, manager.creditAccount.value.balance)
        assertEquals(50, manager.creditAccount.value.totalRefunded)
    }

    @Test
    fun testUpgradeTierGrantsCredits() {
        // Upgrade to CREATOR plan (1500 credits)
        manager.upgradeOrDowngradeTier(SubscriptionTier.CREATOR, BillingPeriod.ANNUAL)

        val details = manager.subscriptionDetails.value
        assertEquals(SubscriptionTier.CREATOR, details.tier)
        assertEquals(BillingPeriod.ANNUAL, details.billingPeriod)
        assertTrue(details.autoRenew)

        // 100 default + 1500 new tier grant = 1600
        assertEquals(1600, manager.creditAccount.value.balance)
    }

    @Test
    fun testAdminOverrideCredits() {
        manager.adminAdjustCredits(10000, "Studio Executive Override")
        assertEquals(10000, manager.creditAccount.value.balance)
    }

    @Test
    fun testCancelSubscriptionSetsStatus() {
        manager.cancelSubscription()
        val details = manager.subscriptionDetails.value
        assertFalse(details.autoRenew)
        assertEquals(SubscriptionStatus.CANCELED, details.status)
    }
}
