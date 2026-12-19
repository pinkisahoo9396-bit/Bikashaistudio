package com.example.editor

import com.example.data.CinemaStudioRepository
import com.example.data.models.TrackType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CinematicLutLibraryTest {

    @Test
    fun libraryContains12UniqueCinematicLutsAcrossAllCategories() {
        val presets = CinematicLutLibrary.presets
        assertEquals(12, presets.size)
        assertEquals(presets.size, presets.map { it.id }.toSet().size)

        LutCategory.entries.filter { it != LutCategory.ALL }.forEach { category ->
            assertTrue(
                "Category ${category.name} should have at least 2 LUTs",
                CinematicLutLibrary.byCategory(category).size >= 2
            )
        }

        presets.forEach { lut ->
            assertTrue(lut.name.isNotBlank())
            assertTrue(lut.shortCode.isNotBlank())
            assertTrue(lut.lutFileTag.endsWith(".cube"))
            assertTrue(lut.contrast in 0.5f..2.0f)
            assertTrue(lut.saturation in 0.0f..2.0f)
            assertTrue(lut.vignette in 0.0f..1.0f)
            assertEquals(lut, CinematicLutLibrary.byIdOrFilterName(lut.id))
            assertEquals(lut, CinematicLutLibrary.byIdOrFilterName(lut.name))
        }
    }

    @Test
    fun legacyFilterAliasesAndFallbacksResolveCleanly() {
        assertEquals(
            CinematicLutLibrary.ID_HOLLYWOOD_TEAL_ORANGE,
            CinematicLutLibrary.byIdOrFilterName("Hollywood Teal & Orange").id
        )
        assertEquals(
            CinematicLutLibrary.ID_BOLLYWOOD_GOLDEN,
            CinematicLutLibrary.byIdOrFilterName("Bollywood Golden").id
        )
        assertEquals(
            CinematicLutLibrary.ID_EASTMAN_NOIR,
            CinematicLutLibrary.byIdOrFilterName("Noir Film Classic").id
        )
        assertEquals(
            CinematicLutLibrary.ID_BLADE_CYBERPUNK,
            CinematicLutLibrary.byIdOrFilterName("Cyberpunk Neon").id
        )
        assertEquals(
            CinematicLutLibrary.ID_REC709_NATURAL,
            CinematicLutLibrary.byIdOrFilterName(null).id
        )
        assertEquals(
            CinematicLutLibrary.ID_REC709_NATURAL,
            CinematicLutLibrary.byIdOrFilterName("unknown_lut_xyz").id
        )
    }

    @Test
    fun categoryAndSearchFiltersWorkAccurately() {
        val kodakSearch = CinematicLutLibrary.search("kodak")
        assertEquals(1, kodakSearch.size)
        assertEquals(CinematicLutLibrary.ID_KODAK_2383, kodakSearch.first().id)

        val filmStock = CinematicLutLibrary.byCategory(LutCategory.FILM_STOCK)
        assertEquals(2, filmStock.size)
        assertTrue(filmStock.all { it.category == LutCategory.FILM_STOCK })

        val noirInHollywood = CinematicLutLibrary.search("noir", LutCategory.HOLLYWOOD)
        assertTrue(noirInHollywood.isEmpty())
    }

    @Test
    fun colorMatrixComputationReturnsIdentityAtZeroIntensityAndGradedAtFullIntensity() {
        val noir = CinematicLutLibrary.byIdOrFilterName(CinematicLutLibrary.ID_EASTMAN_NOIR)

        // At 0% intensity with 0 deltas -> exact 4x5 identity matrix
        val identity = CinematicLutLibrary.computeColorMatrixValues(
            lut = noir,
            intensity = 0f,
            contrastDelta = 0f,
            saturationDelta = 0f,
            warmthDelta = 0f
        )
        assertEquals(20, identity.size)
        assertEquals(1f, identity[0], 0.0001f)
        assertEquals(0f, identity[1], 0.0001f)
        assertEquals(1f, identity[6], 0.0001f)
        assertEquals(1f, identity[12], 0.0001f)
        assertEquals(1f, identity[18], 0.0001f)
        assertEquals(0f, identity[4], 0.0001f)

        // At 100% intensity -> noir desaturates and raises contrast (non-zero contrast translation)
        val graded = CinematicLutLibrary.computeColorMatrixValues(noir, intensity = 1f)
        assertEquals(20, graded.size)
        assertTrue("Expected high-contrast negative offset", graded[4] < -10f)
        assertTrue("Expected desaturated cross-channel luma contribution", graded[1] > 0.5f)
    }

    @Test
    fun blendedPreviewPaletteTransitionsSmoothlyFromNeutralToTargetLut() {
        val neutral = CinematicLutLibrary.byIdOrFilterName(CinematicLutLibrary.ID_REC709_NATURAL)
        val cyber = CinematicLutLibrary.byIdOrFilterName(CinematicLutLibrary.ID_BLADE_CYBERPUNK)

        val atZero = CinematicLutLibrary.computeBlendedPreviewPalette(cyber, intensity = 0f)
        assertEquals(listOf(neutral.highlightHex, neutral.midtoneHex, neutral.shadowHex), atZero)

        val atFull = CinematicLutLibrary.computeBlendedPreviewPalette(cyber, intensity = 1f)
        assertEquals(listOf(cyber.highlightHex, cyber.midtoneHex, cyber.shadowHex), atFull)
        assertNotEquals(atZero, atFull)
    }

    @Test
    fun repositoryColorGradingUpdatesClampsAppliesAllVideoAndResets() {
        val repo = CinemaStudioRepository()

        // Single clip LUT update with out-of-range parameters clamped
        repo.updateClipColorGrade(
            clipId = "c1",
            lutId = CinematicLutLibrary.ID_KODAK_2383,
            intensity = 2.5f,
            contrastDelta = 1.2f,
            saturationDelta = -2.0f,
            warmthDelta = 0.25f
        )
        val updatedC1 = repo.timelineClips.value.first { it.id == "c1" }
        assertEquals(CinematicLutLibrary.ID_KODAK_2383, updatedC1.lutId)
        assertEquals("Kodak 2383 35mm Print", updatedC1.filterName)
        assertEquals(1.0f, updatedC1.lutIntensity, 0.0001f)
        assertEquals(0.5f, updatedC1.colorContrast, 0.0001f)
        assertEquals(-0.5f, updatedC1.colorSaturation, 0.0001f)
        assertEquals(0.25f, updatedC1.colorWarmth, 0.0001f)

        // Track-wide apply affects only VIDEO clips
        repo.applyColorGradeToAllVideoClips(
            lutId = CinematicLutLibrary.ID_BLADE_CYBERPUNK,
            intensity = 0.85f,
            contrastDelta = 0.1f,
            saturationDelta = 0.2f,
            warmthDelta = -0.1f
        )
        val videoClips = repo.timelineClips.value.filter { it.trackType == TrackType.VIDEO }
        val nonVideoClips = repo.timelineClips.value.filter { it.trackType != TrackType.VIDEO }
        assertTrue(videoClips.isNotEmpty())
        assertTrue(videoClips.all {
            it.lutId == CinematicLutLibrary.ID_BLADE_CYBERPUNK &&
                it.lutIntensity == 0.85f &&
                it.filterName == "Blade Runner Neon 2049"
        })
        assertTrue(nonVideoClips.none { it.lutId == CinematicLutLibrary.ID_BLADE_CYBERPUNK })

        // Reset restores Rec.709 Natural Raw
        repo.resetClipColorGrade("c2")
        val resetC2 = repo.timelineClips.value.first { it.id == "c2" }
        assertEquals(CinematicLutLibrary.ID_REC709_NATURAL, resetC2.lutId)
        assertEquals(1.0f, resetC2.lutIntensity, 0.0001f)
        assertEquals(0f, resetC2.colorContrast, 0.0001f)
        assertEquals(0f, resetC2.colorSaturation, 0.0001f)
        assertEquals(0f, resetC2.colorWarmth, 0.0001f)
    }
}
