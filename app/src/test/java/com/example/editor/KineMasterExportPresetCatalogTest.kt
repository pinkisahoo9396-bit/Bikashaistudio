package com.example.editor

import com.example.data.firestore.CinematicAspectRatio
import com.example.data.firestore.ExportCodec
import com.example.data.firestore.ExportFrameRate
import com.example.data.firestore.ExportResolution
import com.example.data.firestore.FirestoreExportPreset
import com.example.data.models.AspectRatioMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KineMasterExportPresetCatalogTest {

    private val allowedResolutions = setOf("4K", "1080p")
    private val allowedFrameRates = setOf(24, 30, 60)
    private val allowedAspectRatios = setOf("2.39:1", "1.85:1", "16:9", "1.90:1", "9:16")
    private val allowedCodecs = setOf("H.264", "H.265 (HEVC)", "AV1 10-bit")
    private val validIdRegex = Regex("^[a-zA-Z0-9_\\-]+$")

    @Test
    fun builtInPresetsCover4K1080pAndSocialMediaAndSatisfyFirestoreRules() {
        val presets = KineMasterExportPresetCatalog.builtInPresets
        assertTrue(presets.size >= 6)
        assertEquals(presets.size, presets.map { it.preset.presetId }.toSet().size)

        // Verify all 3 format categories are represented
        assertTrue(presets.any { it.category == ExportPresetCategory.CINEMA_4K })
        assertTrue(presets.any { it.category == ExportPresetCategory.STUDIO_1080P })
        assertTrue(presets.any { it.category == ExportPresetCategory.SOCIAL_MEDIA })

        // Verify every preset satisfies Firestore security rule invariants
        presets.forEach { item ->
            val p = item.preset
            assertTrue("Invalid presetId: ${p.presetId}", validIdRegex.matches(p.presetId))
            assertTrue("Name length invalid: ${p.name}", p.name.length in 1..80)
            assertTrue("Resolution invalid: ${p.resolution}", p.resolution in allowedResolutions)
            assertTrue("FrameRate invalid: ${p.frameRate}", p.frameRate in allowedFrameRates)
            assertTrue("AspectRatio invalid: ${p.aspectRatio}", p.aspectRatio in allowedAspectRatios)
            assertTrue("Width invalid: ${p.width}", p.width in 640..4096)
            assertTrue("Height invalid: ${p.height}", p.height in 480..4096)
            assertTrue("Bitrate invalid: ${p.bitrateMbps}", p.bitrateMbps in 4..150)
            assertTrue("Codec invalid: ${p.codec}", p.codec in allowedCodecs)
            assertTrue("ColorProfile too long: ${p.colorProfile}", p.colorProfile.length <= 60)

            val renderOpts = p.toRenderExportOptions()
            assertEquals(p.width, renderOpts.width)
            assertEquals(p.height, renderOpts.height)
            assertEquals(p.frameRate, renderOpts.fps)
        }
    }

    @Test
    fun filteringBuiltInAndSavedPresetsByCategoryAndSearchWorksAccurately() {
        val socialOnly = KineMasterExportPresetCatalog.filterBuiltIn(ExportPresetCategory.SOCIAL_MEDIA)
        assertTrue(socialOnly.isNotEmpty())
        assertTrue(socialOnly.all { it.category == ExportPresetCategory.SOCIAL_MEDIA })

        val reelsMatch = KineMasterExportPresetCatalog.filterBuiltIn(query = "reels")
        assertEquals(1, reelsMatch.size)
        assertEquals("9:16", reelsMatch.first().preset.aspectRatio)

        val savedPresets = listOf(
            FirestoreExportPreset(
                id = "p1",
                presetId = "p1",
                name = "Festival 4K Master",
                resolution = "4K",
                aspectRatio = "2.39:1",
                codec = "H.265 (HEVC)"
            ),
            FirestoreExportPreset(
                id = "p2",
                presetId = "p2",
                name = "Client 1080p Cut",
                resolution = "1080p",
                aspectRatio = "16:9",
                codec = "H.264"
            ),
            FirestoreExportPreset(
                id = "p3",
                presetId = "p3",
                name = "TikTok Vertical Promo",
                resolution = "1080p",
                aspectRatio = "9:16",
                codec = "H.264"
            )
        )

        assertEquals(1, KineMasterExportPresetCatalog.filterSaved(savedPresets, ExportPresetCategory.CINEMA_4K).size)
        assertEquals(1, KineMasterExportPresetCatalog.filterSaved(savedPresets, ExportPresetCategory.STUDIO_1080P).size)
        assertEquals(1, KineMasterExportPresetCatalog.filterSaved(savedPresets, ExportPresetCategory.SOCIAL_MEDIA).size)
        assertEquals("p3", KineMasterExportPresetCatalog.filterSaved(savedPresets, query = "tiktok").first().presetId)
    }

    @Test
    fun aspectRatioSyncMapsExportRatiosToKineMasterPreviewModes() {
        assertEquals(AspectRatioMode.SHORTS_9_16, KineMasterExportPresetCatalog.toEditorAspectRatioMode("9:16"))
        assertEquals(AspectRatioMode.ANAMORPHIC_21_9, KineMasterExportPresetCatalog.toEditorAspectRatioMode("2.39:1"))
        assertEquals(AspectRatioMode.CINEMATIC_16_9, KineMasterExportPresetCatalog.toEditorAspectRatioMode("16:9"))
        assertEquals(AspectRatioMode.CINEMATIC_16_9, KineMasterExportPresetCatalog.toEditorAspectRatioMode("1.85:1"))
        assertEquals(AspectRatioMode.CINEMATIC_16_9, KineMasterExportPresetCatalog.toEditorAspectRatioMode(null))
    }

    @Test
    fun fileSizeEstimatorComputesAccurateMbAndGbLabels() {
        assertEquals(0.0, KineMasterExportPresetCatalog.estimateFileSizeMb(45, 0L), 0.0001)
        assertEquals("0.0 MB", KineMasterExportPresetCatalog.formatEstimatedSize(0.0))

        // 16 Mbps video + 0.32 Mbps audio = 16.32 Mbps over 8 seconds -> 16.32 MB
        val estMb = KineMasterExportPresetCatalog.estimateFileSizeMb(bitrateMbps = 16, durationMs = 8_000L)
        assertEquals(16.32, estMb, 0.01)
        assertEquals("16.3 MB", KineMasterExportPresetCatalog.formatEstimatedSize(estMb))

        // Large master render > 1024 MB formats in GB
        val largeMb = KineMasterExportPresetCatalog.estimateFileSizeMb(bitrateMbps = 80, durationMs = 180_000L)
        assertTrue(largeMb > 1024.0)
        assertTrue(KineMasterExportPresetCatalog.formatEstimatedSize(largeMb).endsWith("GB"))
    }

    @Test
    fun buildNormalizedDraftClampsValuesAlignsDimensionsAndPreservesEditId() {
        val draft = KineMasterExportPresetCatalog.buildNormalizedDraft(
            existingId = "preset_custom_01",
            name = "   ",
            resolution = ExportResolution.UHD_4K,
            frameRate = ExportFrameRate.FPS_60,
            aspectRatio = CinematicAspectRatio.VERTICAL_9_16,
            bitrateMbps = 999,
            codec = ExportCodec.AV1_10BIT,
            colorProfile = "",
            includeSubtitles = true,
            includeTitleCard = false,
            isDefault = true
        )

        assertEquals("preset_custom_01", draft.id)
        assertEquals("preset_custom_01", draft.presetId)
        assertEquals("4K 9:16 60fps", draft.name)
        assertEquals(2160, draft.width)
        assertEquals(3840, draft.height)
        assertEquals(0, draft.width % 2)
        assertEquals(0, draft.height % 2)
        assertEquals(150, draft.bitrateMbps)
        assertEquals("AV1 10-bit", draft.codec)
        assertTrue(draft.colorProfile.isNotBlank())
        assertTrue(draft.isDefault)
    }
}
