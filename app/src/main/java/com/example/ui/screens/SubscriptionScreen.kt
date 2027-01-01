package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.BillingPeriod
import com.example.data.models.SubscriptionTier
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

@Composable
fun SubscriptionScreen(viewModel: CinemaStudioViewModel) {
    val subDetails by viewModel.subscriptionCreditManager.subscriptionDetails.collectAsState()
    val creditAccount by viewModel.subscriptionCreditManager.creditAccount.collectAsState()
    var billingPeriod by remember { mutableStateOf(BillingPeriod.MONTHLY) }
    var selectedTier by remember { mutableStateOf(subDetails.tier) }
    var showCheckoutModal by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Surface(
            color = StudioSurfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "BIKASH AI STUDIO TIERS",
                    color = CinemaGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Hollywood AI Cinema Production Subscriptions",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Google Play Billing Sandbox • Safe Server-Side Entitlements • Zero Secret Exposure",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Monthly vs Annual Toggle
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                Surface(
                    color = if (billingPeriod == BillingPeriod.MONTHLY) CinemaGold else Color.Transparent,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { billingPeriod = BillingPeriod.MONTHLY }
                ) {
                    Text(
                        text = "Monthly Billing",
                        color = if (billingPeriod == BillingPeriod.MONTHLY) StudioBackground else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    color = if (billingPeriod == BillingPeriod.ANNUAL) CinemaGold else Color.Transparent,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { billingPeriod = BillingPeriod.ANNUAL }
                ) {
                    Text(
                        text = "Annual Billing (Save ~17%)",
                        color = if (billingPeriod == BillingPeriod.ANNUAL) StudioBackground else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 4 Plans Cards
        SubscriptionTier.values().forEach { tier ->
            val isCurrentPlan = subDetails.tier == tier
            val isSelected = selectedTier == tier
            val price = if (billingPeriod == BillingPeriod.MONTHLY) "$${tier.monthlyPriceUsd}/mo" else "$${tier.annualPriceUsd}/yr"

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) StudioSurfaceVariant else StudioSurface
                ),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) CinemaGold else StudioCardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedTier = tier }
                    .testTag("tier_card_${tier.name.lowercase()}")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(tier.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black)
                            Text(
                                if (tier == SubscriptionTier.FREE) "Free Forever" else price,
                                color = CinemaGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (isCurrentPlan) {
                            Surface(
                                color = NeonEmerald.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(4.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, NeonEmerald)
                            ) {
                                Text(
                                    "CURRENT PLAN",
                                    color = NeonEmerald,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = StudioCardBorder, thickness = 0.5.dp)

                    // Features Checklist
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FeatureRow("AI Generation Credits: ${tier.monthlyCredits} / month", true)
                        FeatureRow("Project Capacity: Up to ${tier.maxProjects} movie productions", true)
                        FeatureRow("Max Render Resolution: ${tier.maxResolution}", true)
                        FeatureRow("Watermark-Free Export: ${if (tier.watermarkFree) "Enabled" else "Standard Watermark"}", tier.watermarkFree)
                        FeatureRow("Commercial Film License: ${if (tier.commercialLicense) "Included" else "Personal Non-Commercial"}", tier.commercialLicense)
                        FeatureRow("Priority Neural Render Queue: ${if (tier.priorityQueue) "High Priority" else "Standard Queue"}", tier.priorityQueue)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    if (!isCurrentPlan) {
                        Button(
                            onClick = {
                                selectedTier = tier
                                showCheckoutModal = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(38.dp).testTag("select_tier_${tier.name.lowercase()}")
                        ) {
                            Text("Switch to ${tier.title}", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Active Status & Cancellation Card
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SUBSCRIPTION STATUS & MANAGEMENT", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Current Tier: ${subDetails.tier.title} (${subDetails.status.name})", color = TextPrimary, fontSize = 11.sp)
                Text("Billing Provider: ${subDetails.paymentProvider}", color = TextSecondary, fontSize = 10.sp)
                Text("Auto-Renew: ${if (subDetails.autoRenew) "Active (Renews monthly/yearly)" else "Canceled (Expires end of period)"}", color = TextSecondary, fontSize = 10.sp)

                if (subDetails.tier != SubscriptionTier.FREE && subDetails.autoRenew) {
                    OutlinedButton(
                        onClick = { viewModel.subscriptionCreditManager.cancelSubscription() },
                        modifier = Modifier.fillMaxWidth().testTag("cancel_sub_button")
                    ) {
                        Text("Cancel Auto-Renew", color = CrimsonRed, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    // Checkout Confirmation Dialog
    if (showCheckoutModal) {
        AlertDialog(
            onDismissRequest = { showCheckoutModal = false },
            title = {
                Text("Confirm Subscription Change", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "You are selecting ${selectedTier.title} (${billingPeriod.name}).",
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                    Text(
                        "Google Play Billing Sandbox verification will confirm this transaction and allocate ${selectedTier.monthlyCredits} AI generation credits immediately.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.subscriptionCreditManager.upgradeOrDowngradeTier(selectedTier, billingPeriod)
                        viewModel.notificationManager.notifySubscriptionTierChanged(selectedTier.title)
                        showCheckoutModal = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold)
                ) {
                    Text("Confirm & Activate", color = StudioBackground, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCheckoutModal = false }) {
                    Text("Dismiss", color = TextSecondary)
                }
            },
            containerColor = StudioSurface
        )
    }
}

@Composable
private fun FeatureRow(text: String, isPositive: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (isPositive) Icons.Default.Check else Icons.Default.Close,
            contentDescription = null,
            tint = if (isPositive) NeonEmerald else TextSecondary,
            modifier = Modifier.size(13.dp)
        )
        Text(text, color = TextPrimary, fontSize = 10.sp)
    }
}
