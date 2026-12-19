package com.example.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ai.SuggestedColorGradePreset
import com.example.data.repository.MovieProductionDataRepository
import com.example.sensors.HandheldMotionPreset
import com.example.sensors.SensorMotionKeyframe
import com.example.sensors.SensorMotionMode
import com.example.sensors.SensorMotionProjectConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MovieProductionDataDaoTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var dao: MovieProductionDataDao
    private lateinit var repository: MovieProductionDataRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.movieProductionDataDao()
        repository = MovieProductionDataRepository(dao)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun repository_persistsScriptSensorMotionAndColorGradeIndependentlyPerProject() = runTest {
        val projectId = "proj-kashi-2099"
        val projectTitle = "KASHI 2099"

        // 1. Save script content
        repository.saveScriptContent(
            projectId = projectId,
            projectTitle = projectTitle,
            scriptTitle = "KASHI 2099 - DRAFT 1",
            scriptContent = "INT. OBSERVATORY - NIGHT\n\nAarav calibrates the brass meridian.",
            breakdownJson = """{"scenes":1,"characters":2,"shots":3}"""
        )

        // 2. Save sensor motion config without overwriting script
        val motionConfig = SensorMotionProjectConfig(
            sceneNumber = 2,
            mode = SensorMotionMode.HANDHELD_SIMULATION,
            preset = HandheldMotionPreset.BOURNE_ACTION,
            intensity = 0.78f,
            frequencyHz = 2.4f,
            stabilizationDamping = 0.30f,
            dutchRollBiasDeg = 4.0f,
            lockHorizon = false,
            targetFps = 24,
            recordedDurationMs = 4000L,
            recordedKeyframes = listOf(
                SensorMotionKeyframe(0L, 1.5f, -2.0f, 0.5f, 9.82f, "Pan"),
                SensorMotionKeyframe(2000L, -3.2f, 4.1f, 8.0f, 10.1f, "Surge")
            )
        )
        repository.saveSensorMotionConfig(projectId, projectTitle, motionConfig)

        // 3. Save color grade + Gemini genre presets without overwriting script or sensor motion
        val noirPreset = SuggestedColorGradePreset(
            presetId = "ai_preset_1_neo_noir",
            presetName = "Monsoon Blade Noir",
            filmGenre = "Neo-Noir Thriller",
            cinematicInspiration = "Deakins wet asphalt cyan and amber practicals",
            lightingDirection = "Cool 4200K rim backlight with warm tungsten practical",
            lookRationale = "Deepens wet reflections while preserving amber skin tones.",
            colorPaletteHex = listOf("#0A1E2B", "#1A5B6B", "#D98A32", "#F6DFB0"),
            exposure = 0.25f,
            contrast = 1.35f,
            highlights = 1.08f,
            shadows = 0.86f,
            saturation = 1.12f,
            temperature = -0.28f,
            tint = -0.05f,
            whiteBalanceKelvin = 4800
        )
        val activeGrade = noirPreset.toEditColorGradeEntity(projectId, 0)
        repository.saveColorGradeData(
            projectId = projectId,
            projectTitle = projectTitle,
            activeGrade = activeGrade,
            activePresetName = noirPreset.presetName,
            activeGenre = noirPreset.filmGenre,
            presets = listOf(noirPreset)
        )

        // Verify reactive Flow query returns all three persisted domains intact
        val observed = repository.observeProjectProductionData(projectId).first()
        assertNotNull(observed)
        requireNotNull(observed)

        assertEquals(projectTitle, observed.projectTitle)
        assertEquals("KASHI 2099 - DRAFT 1", observed.scriptTitle)
        assertTrue(observed.scriptContent.contains("brass meridian"))
        assertEquals(9, observed.scriptWordCount)
        assertTrue(observed.scriptBreakdownJson.contains("\"shots\":3"))

        val decodedMotion = MovieProductionDataCodec.decodeSensorMotion(observed.sensorMotionConfigJson)
        assertNotNull(decodedMotion)
        requireNotNull(decodedMotion)
        assertEquals(2, decodedMotion.sceneNumber)
        assertEquals(HandheldMotionPreset.BOURNE_ACTION, decodedMotion.preset)
        assertEquals(2, decodedMotion.recordedKeyframes.size)
        assertEquals("HANDHELD_SIMULATION", observed.sensorMotionMode)
        assertTrue(observed.sensorMotionDirective.isNotBlank())

        assertEquals("Monsoon Blade Noir", observed.activeColorGradePresetName)
        assertEquals("Neo-Noir Thriller", observed.activeColorGradeGenre)
        val decodedGrade = MovieProductionDataCodec.decodeColorGrade(observed.activeColorGradeJson, projectId)
        assertNotNull(decodedGrade)
        assertEquals(4800, decodedGrade?.whiteBalanceKelvin)
        assertEquals(1.35f, decodedGrade?.contrast ?: 0f, 0.01f)

        val decodedPresets = MovieProductionDataCodec.decodeColorGradePresets(observed.savedColorGradePresetsJson)
        assertEquals(1, decodedPresets.size)
        assertEquals("Monsoon Blade Noir", decodedPresets[0].presetName)
        assertEquals(4, decodedPresets[0].colorPaletteHex.size)
    }

    @Test
    fun dao_isolatesMultipleProjectsAndSupportsDelete() = runTest {
        dao.upsert(
            MovieProductionDataEntity(
                projectId = "proj-alpha",
                projectTitle = "ALPHA",
                scriptTitle = "Alpha Script",
                scriptContent = "EXT. DESERT - DAY",
                scriptWordCount = 4,
                updatedAt = 1000L
            )
        )
        dao.upsert(
            MovieProductionDataEntity(
                projectId = "proj-beta",
                projectTitle = "BETA",
                scriptTitle = "Beta Script",
                scriptContent = "INT. ORBITAL STATION - NIGHT",
                scriptWordCount = 5,
                updatedAt = 2000L
            )
        )

        val all = dao.observeAllProductionData().first()
        assertEquals(2, all.size)
        assertEquals("proj-beta", all[0].projectId)
        assertEquals("proj-alpha", all[1].projectId)

        val updatedRows = dao.updateScriptContent(
            projectId = "proj-alpha",
            scriptTitle = "Alpha Revised",
            scriptContent = "EXT. DESERT - SUNSET\nSandstorm rises.",
            scriptWordCount = 6,
            updatedAt = 3000L
        )
        assertEquals(1, updatedRows)
        assertEquals("Alpha Revised", dao.getByProjectId("proj-alpha")?.scriptTitle)

        repository.deleteProjectProductionData("proj-alpha")
        assertNull(dao.getByProjectId("proj-alpha"))
        assertEquals(1, dao.getAllProductionData().size)
    }

    @Test
    fun migration13To14_createsMovieProductionDataTableCleanly() {
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null) // in-memory SQLite DB
            .callback(object : SupportSQLiteOpenHelper.Callback(13) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    // Simulate v13 schema before migration
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val openHelper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        try {
            val db = openHelper.writableDatabase
            CinemaAppDatabase.MIGRATION_13_14.migrate(db)

            val cursor = db.query(
                "SELECT name FROM sqlite_master WHERE type='table' AND name='movie_production_data'"
            )
            cursor.use {
                assertTrue("movie_production_data table must exist after MIGRATION_13_14", it.moveToFirst())
            }

            db.execSQL(
                """
                INSERT INTO movie_production_data (
                    projectId, projectTitle, scriptTitle, scriptContent, scriptBreakdownJson,
                    scriptWordCount, sensorMotionConfigJson, sensorMotionDirective, sensorMotionMode,
                    activeColorGradePresetName, activeColorGradeGenre, activeColorGradeJson,
                    savedColorGradePresetsJson, updatedAt
                ) VALUES (
                    'proj-mig-1', 'MIGRATION TEST', 'Script', 'INT. LAB - NIGHT', '',
                    4, '{}', 'Steadicam Float', 'HANDHELD_SIMULATION',
                    'Neo-Noir', 'Neo-Noir Thriller', '{}', '[]', 123456
                )
                """.trimIndent()
            )

            val verifyCursor = db.query(
                "SELECT projectTitle, activeColorGradePresetName FROM movie_production_data WHERE projectId='proj-mig-1'"
            )
            verifyCursor.use {
                assertTrue(it.moveToFirst())
                assertEquals("MIGRATION TEST", it.getString(0))
                assertEquals("Neo-Noir", it.getString(1))
            }
        } finally {
            openHelper.close()
        }
    }
}
