package com.example.security

import com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
import com.example.data.local.Tier31DepartmentMessageEntity
import com.example.tier3.brain.Tier31CompanyBrainFirestoreSync
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression test suite verifying all in-repo Permission Denied audit repairs:
 * 1. Immutable createdAt preservation on Firestore document updates (prevents PERMISSION_DENIED
 *    across 10 sync repositories / 27 collections enforcing incoming().createdAt == existing().createdAt).
 * 2. Tier 3.1/3.2 Company Brain messageType normalization to firestore.rules allowlist
 *    (['HANDOFF', 'DIRECTIVE', 'QC_FEEDBACK', 'APPROVAL_ESCALATION']).
 */
class PermissionDeniedAuditRepairTest {

    @Test
    fun buildUpsertPayload_onCreate_includesServerCreatedAtAndUpdatedAt() {
        val sentinelTs = "SERVER_TIMESTAMP_SENTINEL"
        val base = mapOf<String, Any>(
            "userId" to "owner_uid_1",
            "projectId" to "proj_alpha",
            "status" to "IN_PROGRESS"
        )

        val payload = FirestoreImmutableCreatedAtUpsert.buildUpsertPayload(
            basePayload = base,
            documentExists = false,
            includeUpdatedAt = true,
            serverTimestampValue = sentinelTs
        )

        assertEquals(sentinelTs, payload["createdAt"])
        assertEquals(sentinelTs, payload["updatedAt"])
        assertEquals("IN_PROGRESS", payload["status"])
    }

    @Test
    fun buildUpsertPayload_onUpdate_omitsCreatedAtToPreserveImmutableRule() {
        val sentinelTs = "SERVER_TIMESTAMP_SENTINEL"
        val base = mapOf<String, Any>(
            "userId" to "owner_uid_1",
            "projectId" to "proj_alpha",
            "status" to "COMPLETED",
            "createdAt" to "SHOULD_BE_STRIPPED"
        )

        val payload = FirestoreImmutableCreatedAtUpsert.buildUpsertPayload(
            basePayload = base,
            documentExists = true,
            includeUpdatedAt = true,
            serverTimestampValue = sentinelTs
        )

        assertFalse("createdAt must be omitted on merge update to satisfy incoming().createdAt == existing().createdAt", payload.containsKey("createdAt"))
        assertEquals(sentinelTs, payload["updatedAt"])
        assertEquals("COMPLETED", payload["status"])
    }

    @Test
    fun buildUpsertPayload_onUpdateWithoutUpdatedAtField_respectsHasOnlySchema() {
        val sentinelTs = "SERVER_TIMESTAMP_SENTINEL"
        val base = mapOf<String, Any>(
            "userId" to "owner_uid_1",
            "approvalId" to "apr_001",
            "status" to "APPROVED"
        )

        val createPayload = FirestoreImmutableCreatedAtUpsert.buildUpsertPayload(
            basePayload = base,
            documentExists = false,
            includeUpdatedAt = false,
            serverTimestampValue = sentinelTs
        )
        assertTrue(createPayload.containsKey("createdAt"))
        assertFalse(createPayload.containsKey("updatedAt"))

        val updatePayload = FirestoreImmutableCreatedAtUpsert.buildUpsertPayload(
            basePayload = base,
            documentExists = true,
            includeUpdatedAt = false,
            serverTimestampValue = sentinelTs
        )
        assertFalse(updatePayload.containsKey("createdAt"))
        assertFalse(updatePayload.containsKey("updatedAt"))
        assertEquals("APPROVED", updatePayload["status"])
    }

    @Test
    fun companyBrainSync_normalizesLegacyStageHandoffToFirestoreAllowedEnum() {
        val sync = Tier31CompanyBrainFirestoreSync(context = null)
        val msg = Tier31DepartmentMessageEntity(
            messageId = "msg_001",
            projectId = "proj_cinema_01",
            fromDepartment = "STORY_SCREENPLAY",
            toDepartment = "FILM_PRODUCTION",
            taskId = "task_001",
            messageType = "STAGE_HANDOFF",
            approvedInputRefsJson = "[]",
            structuredOutputPayloadJson = """{"step":1}""",
            acknowledged = false,
            createdAt = 1_700_000_000_000L
        )

        val payload = sync.buildMessagePayload("owner_uid_1", msg)
        assertEquals("HANDOFF", payload["messageType"])
        assertTrue(Tier31CompanyBrainFirestoreSync.ALLOWED_FIRESTORE_MESSAGE_TYPES.contains(payload["messageType"]))
    }

    @Test
    fun companyBrainSync_preservesAllCanonicalMessageTypesAndNormalizesLegacyAliases() {
        val sync = Tier31CompanyBrainFirestoreSync(context = null)
        assertEquals("HANDOFF", sync.normalizeMessageType("HANDOFF"))
        assertEquals("DIRECTIVE", sync.normalizeMessageType("DIRECTIVE"))
        assertEquals("QC_FEEDBACK", sync.normalizeMessageType("QC_FEEDBACK"))
        assertEquals("APPROVAL_ESCALATION", sync.normalizeMessageType("APPROVAL_ESCALATION"))
        assertEquals("HANDOFF", sync.normalizeMessageType("STAGE_HANDOFF"))
        assertEquals("HANDOFF", sync.normalizeMessageType("COMPLETION_REPORT"))
        assertEquals("QC_FEEDBACK", sync.normalizeMessageType("REVIEW_REQUEST"))
    }
}
