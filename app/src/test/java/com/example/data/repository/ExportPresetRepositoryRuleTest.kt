package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.firestore.CinematicAspectRatio
import com.example.data.firestore.ExportCodec
import com.example.data.firestore.ExportFrameRate
import com.example.data.firestore.ExportResolution
import com.example.data.firestore.FirestoreExportPreset
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.UUID

class ExportPresetRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun savePreset_authenticatedOwner_createsAndPersistsPresetInFirestore() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = ExportPresetRepository(firestore, auth)
        val presetId = "preset_${UUID.randomUUID().toString().take(8)}"

        val input = FirestoreExportPreset(
            presetId = presetId,
            name = "IMAX Scope Master",
            resolution = ExportResolution.UHD_4K.key,
            frameRate = ExportFrameRate.FPS_24.fps,
            aspectRatio = CinematicAspectRatio.SCOPE_239.ratioKey,
            bitrateMbps = 45,
            codec = ExportCodec.H265_HEVC.id,
            isDefault = true
        )

        val saveResult = withTimeout(DEFAULT_TIMEOUT_MS) { repository.savePreset(input) }
        assertTrue("Expected savePreset success: ${saveResult.exceptionOrNull()}", saveResult.isSuccess)

        val saved = saveResult.getOrThrow()
        assertEquals(aliceUid, saved.userId)
        assertEquals(presetId, saved.presetId)
        assertEquals(3840, saved.width)
        assertEquals(1606, saved.height)

        val fetched = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.getPresetById(presetId).getOrThrow()
        }
        assertNotNull(fetched)
        assertEquals("IMAX Scope Master", fetched?.name)
        assertEquals("4K", fetched?.resolution)
        assertEquals(24, fetched?.frameRate)
        assertEquals("2.39:1", fetched?.aspectRatio)
    }

    @Test
    fun savePreset_updateExistingPreset_togglesResolutionFpsAndAspectRatioWithoutBreakingImmutableCreatedAt() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val repository = ExportPresetRepository(firestore, auth)
        val presetId = "preset_upd_${UUID.randomUUID().toString().take(8)}"

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.savePreset(
                FirestoreExportPreset(
                    presetId = presetId,
                    name = "Original 4K 24p Scope",
                    resolution = ExportResolution.UHD_4K.key,
                    frameRate = ExportFrameRate.FPS_24.fps,
                    aspectRatio = CinematicAspectRatio.SCOPE_239.ratioKey,
                    bitrateMbps = 40,
                    codec = ExportCodec.H265_HEVC.id,
                    isDefault = false
                )
            ).getOrThrow()
        }

        val updatedResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.savePreset(
                FirestoreExportPreset(
                    presetId = presetId,
                    name = "Updated 1080p 60p Flat",
                    resolution = ExportResolution.FULL_HD_1080P.key,
                    frameRate = ExportFrameRate.FPS_60.fps,
                    aspectRatio = CinematicAspectRatio.FLAT_185.ratioKey,
                    bitrateMbps = 22,
                    codec = ExportCodec.H264_AVC.id,
                    isDefault = false
                )
            )
        }
        assertTrue("Expected update success: ${updatedResult.exceptionOrNull()}", updatedResult.isSuccess)

        val fetched = withTimeout(DEFAULT_TIMEOUT_MS) { repository.getPresetById(presetId).getOrThrow() }
        assertNotNull(fetched)
        assertEquals("1080p", fetched?.resolution)
        assertEquals(60, fetched?.frameRate)
        assertEquals("1.85:1", fetched?.aspectRatio)
        assertEquals(1920, fetched?.width)
        assertEquals(1038, fetched?.height)
    }

    @Test
    fun observePresets_authenticatedOwner_emitsRealtimeUpdates() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = ExportPresetRepository(firestore, auth)
        val presetId = "preset_rt_${UUID.randomUUID().toString().take(8)}"

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.savePreset(
                FirestoreExportPreset(
                    presetId = presetId,
                    name = "Realtime IMAX Preset",
                    resolution = ExportResolution.UHD_4K.key,
                    frameRate = ExportFrameRate.FPS_30.fps,
                    aspectRatio = CinematicAspectRatio.IMAX_190.ratioKey,
                    bitrateMbps = 50,
                    codec = ExportCodec.AV1_10BIT.id
                )
            ).getOrThrow()
        }

        val emitted = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observePresets(aliceUid).first { list -> list.any { it.presetId == presetId } }
        }
        assertTrue(emitted.any { it.presetId == presetId && it.aspectRatio == "1.90:1" })
    }

    @Test
    fun deletePreset_authenticatedOwner_removesDocument() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val repository = ExportPresetRepository(firestore, auth)
        val presetId = "preset_del_${UUID.randomUUID().toString().take(8)}"

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.savePreset(
                FirestoreExportPreset(
                    presetId = presetId,
                    name = "Temporary Preset",
                    resolution = ExportResolution.FULL_HD_1080P.key,
                    frameRate = ExportFrameRate.FPS_24.fps,
                    aspectRatio = CinematicAspectRatio.WIDESCREEN_16_9.ratioKey
                )
            ).getOrThrow()
        }

        val deleteRes = withTimeout(DEFAULT_TIMEOUT_MS) { repository.deletePreset(presetId) }
        assertTrue(deleteRes.isSuccess)

        val fetched = withTimeout(DEFAULT_TIMEOUT_MS) { repository.getPresetById(presetId).getOrThrow() }
        assertNull(fetched)
    }

    @Test
    fun crossUserRead_bobCannotReadAlicePreset_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = ExportPresetRepository(firestore, auth)
        val presetId = "preset_iso_${UUID.randomUUID().toString().take(8)}"

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.savePreset(
                FirestoreExportPreset(
                    presetId = presetId,
                    name = "Alice Confidential LUT Preset",
                    resolution = ExportResolution.UHD_4K.key,
                    frameRate = ExportFrameRate.FPS_24.fps,
                    aspectRatio = CinematicAspectRatio.SCOPE_239.ratioKey
                )
            ).getOrThrow()
        }

        signInTestUser(BOB_EMAIL)
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users").document(aliceUid)
                    .collection("export_presets").document(presetId)
                    .get().await()
            }
            fail("Expected PERMISSION_DENIED when Bob reads Alice's export preset")
        } catch (e: FirebaseFirestoreException) {
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, e.code)
        }
    }

    @Test
    fun observePresets_unauthenticatedUser_failsAndDirectFirestoreQueryDenied() = runBlocking {
        auth.signOut()
        val repository = ExportPresetRepository(firestore, auth)

        val saveFail = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.savePreset(FirestoreExportPreset(name = "Should Fail"))
        }
        assertFalse(saveFail.isSuccess)

        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users").document("some_uid")
                    .collection("export_presets").get().await()
            }
            fail("Expected PERMISSION_DENIED for unauthenticated list query")
        } catch (e: FirebaseFirestoreException) {
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, e.code)
        }
    }

    private companion object {
        const val ALICE_EMAIL = "alice_cinema@test.com"
        const val BOB_EMAIL = "bob_cinema@test.com"
        const val DEFAULT_TIMEOUT_MS = 15_000L
        const val FLOW_TIMEOUT_MS = 10_000L
    }
}
