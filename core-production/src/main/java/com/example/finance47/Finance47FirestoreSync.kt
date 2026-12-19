package com.example.finance47

import android.content.Context
import android.util.Log
import com.example.data.local.M68ExpansionProposalEntity
import com.example.data.local.M68ProcurementOrderEntity
import com.example.data.local.M68TreasuryAuditEntity
import com.example.data.local.M68TreasuryMandateEntity
import com.example.data.local.Phase47FinanceAuditLogEntity
import com.example.data.local.Phase47FinanceControlEntity
import com.example.data.local.Phase47FinancialLedgerEntity
import com.example.data.local.Phase47PaymentGatewayEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Zero-trust Cloud Firestore sync for Phases 46–47 & Module 68 AI Finance & Treasury System.
 * Never writes raw banking credentials, passwords, OTPs, PINs, or payment secret keys.
 */
class Finance47FirestoreSync(private val context: Context?) {

    private fun resolveDbAndUid(): Pair<FirebaseFirestore, String>? {
        val ctx = context ?: return null
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) return null
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx) }.getOrNull()
        if (dbId.isNullOrBlank()) return null
        val db = runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull() ?: return null
        return db to uid
    }

    suspend fun syncGateway(gateway: Phase47PaymentGatewayEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "gatewayId" to gateway.gatewayId,
                "providerName" to gateway.providerName.take(80),
                "mode" to gateway.mode,
                "honestStatus" to gateway.honestStatus,
                "merchantKycStatus" to gateway.merchantKycStatus,
                "productionApprovedByOwner" to gateway.productionApprovedByOwner,
                "hasBankingCredentialsStored" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("finance_gateways").document(gateway.gatewayId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncGateway deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncLedgerEntry(entry: Phase47FinancialLedgerEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "entryId" to entry.entryId,
                "idempotencyKey" to entry.idempotencyKey,
                "ledgerType" to entry.ledgerType,
                "revenueOrExpenseChannel" to entry.revenueOrExpenseChannel,
                "gatewayId" to entry.gatewayId,
                "grossAmountInr" to entry.grossAmountInr.coerceAtLeast(0.0),
                "netAmountInr" to entry.netAmountInr.coerceAtLeast(0.0),
                "settlementStatus" to entry.settlementStatus,
                "isSandboxOrSimulated" to entry.isSandboxOrSimulated,
                "isVerifiedActual" to entry.isVerifiedActual
            )
            val docRef = db.collection("users").document(uid)
                .collection("finance_ledger").document(entry.entryId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = false)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncLedgerEntry deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncControl(control: Phase47FinanceControlEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "configId" to control.configId,
                "ownerName" to control.ownerName,
                "monthlyBudgetLimitInr" to control.monthlyBudgetLimitInr.coerceAtLeast(0.0),
                "emergencyPaymentStopActive" to control.emergencyPaymentStopActive,
                "nonEssentialSpendingPaused" to control.nonEssentialSpendingPaused,
                "verifiedActualRevenueInr" to control.verifiedActualRevenueInr.coerceAtLeast(0.0),
                "verifiedActualExpensesInr" to control.verifiedActualExpensesInr.coerceAtLeast(0.0),
                "projectedMonthlyRevenueInr" to control.projectedMonthlyRevenueInr.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("finance_control").document(control.configId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncControl deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncAuditLog(log: Phase47FinanceAuditLogEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "auditId" to log.auditId,
                "actor" to log.actor.take(60),
                "category" to log.category,
                "summary" to log.summary.take(1000),
                "severity" to log.severity,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("finance_audit_logs").document(log.auditId)
                .set(payload).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncAuditLog deferred (Room preserved): ${e.message}")
        }
    }

    // ==================== MODULE 68 TREASURY SYNC ====================

    suspend fun syncTreasuryMandate(mandate: M68TreasuryMandateEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "mandateId" to mandate.mandateId,
                "budgetMode" to mandate.budgetMode,
                "mandateActive" to mandate.mandateActive,
                "emergencySpendingSuspended" to mandate.emergencySpendingSuspended,
                "ownerVerifiedPaymentAccountConfigured" to mandate.ownerVerifiedPaymentAccountConfigured,
                "paymentProviderAutoAuthSupported" to mandate.paymentProviderAutoAuthSupported,
                "maxSingleTransactionInr" to mandate.maxSingleTransactionInr.coerceAtLeast(0.0),
                "dailySpendingLimitInr" to mandate.dailySpendingLimitInr.coerceAtLeast(0.0),
                "monthlySpendingLimitInr" to mandate.monthlySpendingLimitInr.coerceAtLeast(0.0),
                "hasBankingCredentialsStored" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("treasury_mandate").document(mandate.mandateId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncTreasuryMandate deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncTreasuryProcurement(order: M68ProcurementOrderEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "procurementId" to order.procurementId,
                "idempotencyKey" to order.idempotencyKey,
                "title" to order.title.take(140),
                "categoryCode" to order.categoryCode,
                "selectedVendorId" to order.selectedVendorId.take(64),
                "selectedVendorName" to order.selectedVendorName.take(80),
                "totalAmountInr" to order.totalAmountInr.coerceAtLeast(0.0),
                "executionStatus" to order.executionStatus,
                "refundStatus" to order.refundStatus,
                "suspiciousFlagged" to order.suspiciousFlagged
            )
            val docRef = db.collection("users").document(uid)
                .collection("treasury_procurements").document(order.procurementId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = false)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncTreasuryProcurement deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncTreasuryExpansion(proposal: M68ExpansionProposalEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "proposalId" to proposal.proposalId,
                "areaCode" to proposal.areaCode,
                "title" to proposal.title.take(120),
                "proposedInvestmentInr" to proposal.proposedInvestmentInr.coerceAtLeast(0.0),
                "necessityScore" to proposal.necessityScore.coerceIn(0, 100),
                "affordabilityPassed" to proposal.affordabilityPassed,
                "lawfulness18PlusVerified" to proposal.lawfulness18PlusVerified,
                "decisionStatus" to proposal.decisionStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("treasury_expansions").document(proposal.proposalId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncTreasuryExpansion deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncTreasuryAuditLog(log: M68TreasuryAuditEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "auditId" to log.auditId,
                "actor" to log.actor.take(60),
                "eventCategory" to log.eventCategory,
                "amountInr" to log.amountInr.coerceAtLeast(0.0),
                "summary" to log.summary.take(1000),
                "severity" to log.severity,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("treasury_audit_logs").document(log.auditId)
                .set(payload).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncTreasuryAuditLog deferred (Room preserved): ${e.message}")
        }
    }

    companion object {
        private const val TAG = "Finance47Sync"
    }
}
