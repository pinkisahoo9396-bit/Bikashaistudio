package com.example.ai.providers

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CharacterDnaEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.MovieProjectEntity
import com.example.data.local.ScreenplaySceneEntity
import com.example.data.local.StoryIntelligenceEntity
import com.example.data.local.StoryboardShotEntity
import com.example.data.local.WorldBuildingEntity
import com.example.editor.EditorTimelineClip
import com.example.editor.EditorTrackType
import com.example.security.EncryptedSecretManager
import com.example.testing.FirebaseTestIsolation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProviderAvailabilityManagerTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        EncryptedSecretManager.getInstance(context).clearAllSecrets()
    }

    @After
    fun tearDown() {
        EncryptedSecretManager.getInstance(context).clearAllSecrets()
        database.close()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    @Test
    fun allThirdPartyProvidersDefaultToApiNotConfiguredAndGeminiRequiresRealTestBeforeReady() = runBlocking {
        val onlineChecker = object : NetworkConnectivityChecker {
            override fun isNetworkAvailable(): Boolean = true
        }
        val configuredProber = object : GeminiLiveConnectionProber {
            override fun isFirebaseConfigured(): Boolean = true
            override suspend fun testLiveAuthenticatedConnection(): ProviderProbeOutcome =
                ProviderProbeOutcome.VerifiedReady(latencyMs = 142L, detail = "Authenticated Gemini Developer API OK")
        }

        val manager = ProviderAvailabilityManager(
            context = context,
            providerConfigDao = database.providerConfigDao(),
            connectivityChecker = onlineChecker,
            geminiProber = configuredProber
        )

        val initial = manager.refreshAvailability()
        assertEquals(9, initial.size)

        // INVARIANT: Even with Firebase configured, Gemini MUST NOT be READY before real connection test
        val geminiBeforeTest = initial.first { it.provider == ManagedStudioProvider.GEMINI }
        assertEquals(ProviderAvailabilityStatus.NOT_TESTED, geminiBeforeTest.status)
        assertFalse(geminiBeforeTest.hasVerifiedLiveConnection)
        assertFalse(manager.isProviderReady(ManagedStudioProvider.GEMINI))

        // ALL 8 optional third-party providers MUST report API NOT CONFIGURED
        val requiredUnconfigured = listOf(
            ManagedStudioProvider.SEEDANCE,
            ManagedStudioProvider.RUNWAY,
            ManagedStudioProvider.LUMA,
            ManagedStudioProvider.MIDJOURNEY,
            ManagedStudioProvider.OPENAI_TTS,
            ManagedStudioProvider.LIP_SYNC,
            ManagedStudioProvider.MUSIC,
            ManagedStudioProvider.SOUND_EFFECTS
        )
        requiredUnconfigured.forEach { provider ->
            val entry = initial.first { it.provider == provider }
            assertEquals("${provider.displayName} must be API_NOT_CONFIGURED", ProviderAvailabilityStatus.API_NOT_CONFIGURED, entry.status)
            assertEquals("API NOT CONFIGURED", entry.status.label)
            assertFalse(entry.isExplicitlyEnabled)
            assertFalse(entry.hasVerifiedLiveConnection)
        }

        // Only AFTER real authenticated connection test succeeds does Gemini become READY
        val geminiAfterTest = manager.testProviderConnection(ManagedStudioProvider.GEMINI)
        assertEquals(ProviderAvailabilityStatus.READY, geminiAfterTest.status)
        assertTrue(geminiAfterTest.hasVerifiedLiveConnection)
        assertEquals(142L, geminiAfterTest.lastLatencyMs)
        assertTrue(manager.isProviderReady(ManagedStudioProvider.GEMINI))
    }

    @Test
    fun unconfiguredFirebaseAndFailedAuthNeverMarkGeminiReady() = runBlocking {
        val onlineChecker = object : NetworkConnectivityChecker {
            override fun isNetworkAvailable(): Boolean = true
        }
        // 1. Real FirebaseAiLogicGeminiProber in JVM without initialized FirebaseApp
        val realProber = FirebaseAiLogicGeminiProber(
            context = context,
            connectivityChecker = onlineChecker
        )
        val unconfiguredManager = ProviderAvailabilityManager(
            context = context,
            providerConfigDao = database.providerConfigDao(),
            connectivityChecker = onlineChecker,
            geminiProber = realProber
        )
        val probedUnconfigured = unconfiguredManager.testProviderConnection(ManagedStudioProvider.GEMINI)
        assertEquals(ProviderAvailabilityStatus.API_NOT_CONFIGURED, probedUnconfigured.status)
        assertFalse(probedUnconfigured.hasVerifiedLiveConnection)

        // 2. Firebase initialized, but App Check / auth fails on real call -> CONNECTION_FAILED
        val failingAuthProber = object : GeminiLiveConnectionProber {
            override fun isFirebaseConfigured(): Boolean = true
            override suspend fun testLiveAuthenticatedConnection(): ProviderProbeOutcome =
                ProviderProbeOutcome.Failed("HTTP 403 App Check token rejected", latencyMs = 88L)
        }
        val failingManager = ProviderAvailabilityManager(
            context = context,
            providerConfigDao = database.providerConfigDao(),
            connectivityChecker = onlineChecker,
            geminiProber = failingAuthProber
        )
        val failedEntry = failingManager.testProviderConnection(ManagedStudioProvider.GEMINI)
        assertEquals(ProviderAvailabilityStatus.CONNECTION_FAILED, failedEntry.status)
        assertFalse(failedEntry.hasVerifiedLiveConnection)
        assertTrue(failedEntry.lastError.orEmpty().contains("403"))
    }

    @Test
    fun apiNotConfiguredThirdPartyTestRefusesToFabricateReadyStatus() = runBlocking {
        val onlineChecker = object : NetworkConnectivityChecker {
            override fun isNetworkAvailable(): Boolean = true
        }
        val manager = ProviderAvailabilityManager(
            context = context,
            providerConfigDao = database.providerConfigDao(),
            connectivityChecker = onlineChecker
        )

        val runwayResult = manager.testProviderConnection(ManagedStudioProvider.RUNWAY)
        assertEquals(ProviderAvailabilityStatus.API_NOT_CONFIGURED, runwayResult.status)
        assertFalse(runwayResult.hasVerifiedLiveConnection)

        val seedanceResult = manager.testProviderConnection(ManagedStudioProvider.SEEDANCE)
        assertEquals(ProviderAvailabilityStatus.API_NOT_CONFIGURED, seedanceResult.status)
        assertFalse(seedanceResult.hasVerifiedLiveConnection)

        // Even saving opt-in credentials MUST keep status NOT_TESTED until real HTTPS test passes
        ExternalProviderSecretsBootstrap.syncSpecs(
            context = context,
            providerConfigDao = database.providerConfigDao(),
            specs = listOf(
                BuildConfigProviderSpec(
                    providerId = ManagedStudioProvider.RUNWAY.providerId,
                    displayName = "Runway",
                    rawApiKey = "sk-opt-in-runway-test-key",
                    endpointUrl = "https://proxy.bikash.dev/v1/runway"
                )
            )
        )
        val refreshed = manager.refreshAvailability().first { it.provider == ManagedStudioProvider.RUNWAY }
        assertEquals(ProviderAvailabilityStatus.NOT_TESTED, refreshed.status)
        assertFalse(refreshed.hasVerifiedLiveConnection)
    }

    @Test
    fun offlineBehaviorReportsOfflineHonestlyWhileKeepingNoKeyLocalFeaturesAvailable() = runBlocking {
        val offlineChecker = object : NetworkConnectivityChecker {
            override fun isNetworkAvailable(): Boolean = false
        }
        val configuredOfflineProber = object : GeminiLiveConnectionProber {
            override fun isFirebaseConfigured(): Boolean = true
            override suspend fun testLiveAuthenticatedConnection(): ProviderProbeOutcome =
                ProviderProbeOutcome.Offline("Device is offline.")
        }

        val manager = ProviderAvailabilityManager(
            context = context,
            providerConfigDao = database.providerConfigDao(),
            connectivityChecker = offlineChecker,
            geminiProber = configuredOfflineProber
        )

        val entries = manager.refreshAvailability()
        val gemini = entries.first { it.provider == ManagedStudioProvider.GEMINI }
        assertEquals(ProviderAvailabilityStatus.OFFLINE, gemini.status)
        assertFalse(gemini.hasVerifiedLiveConnection)

        val probedOffline = manager.testProviderConnection(ManagedStudioProvider.GEMINI)
        assertEquals(ProviderAvailabilityStatus.OFFLINE, probedOffline.status)

        // Verify all 9 required No-Key Local Development features are clearly tagged LOCAL_ON_DEVICE & offline-ready
        val capabilities = manager.noKeyDevelopmentCapabilities()
        val localCapabilities = capabilities.filter { it.origin == FeatureExecutionOrigin.LOCAL_ON_DEVICE }
        assertEquals(9, localCapabilities.size)
        assertTrue(localCapabilities.all { it.availableOffline && it.availableWithoutThirdPartyKeys })
        assertTrue(capabilities.any { it.origin == FeatureExecutionOrigin.FIREBASE_AI_LOGIC && it.availableWithoutThirdPartyKeys })
        assertTrue(capabilities.any { it.origin == FeatureExecutionOrigin.EXTERNAL_THIRD_PARTY_API && !it.availableWithoutThirdPartyKeys })

        val summary = manager.noKeySummary.value
        assertTrue(summary.noKeyDevelopmentActive)
        assertFalse(summary.isDeviceOnline)
        assertFalse(summary.geminiVerifiedReady)
        assertEquals(0, summary.configuredThirdPartyCount)
        assertEquals(9, summary.localFeaturesCount)
    }

    @Test
    fun noKeyOfflineProjectPersistenceRoundTripsAllCoreCreativeModulesInRoom() = runBlocking {
        val projectId = "proj-nokey-starter-01"

        // 1. Movie Project
        database.movieProjectDao().insertOrUpdate(
            MovieProjectEntity(
                projectId = projectId,
                title = "Monsoon Echoes",
                genre = "Sci-Fi Drama",
                language = "Hindi",
                durationMinutes = 95,
                visualStyle = "Neo-Noir Rain",
                videoQuality = "1080p Draft",
                status = "Draft",
                scenesCount = 1,
                completionPercent = 15,
                lastEdited = "Just now",
                synopsis = "Created completely offline in No-Key Development Mode."
            )
        )

        // 2. Story Architecture
        database.storyIntelligenceDao().insertOrUpdate(
            StoryIntelligenceEntity(
                projectId = projectId,
                movieTitle = "Monsoon Echoes",
                genre = "Sci-Fi Drama",
                language = "Hindi",
                durationMinutes = 95,
                storyConcept = "A sound engineer uncovers buried memories in Mumbai rain.",
                targetAudience = "General",
                visualStyle = "Neo-Noir Rain",
                logline = "A sound engineer uncovers buried memories in Mumbai rain.",
                synopsis = "Local synopsis without any cloud API keys.",
                completeStory = "Complete local draft written without third-party APIs.",
                beginning = "Act 1 local draft",
                middle = "Act 2 local draft",
                climax = "Signal peak inside the flooded broadcast tower.",
                ending = "Act 3 local draft"
            )
        )

        // 3. Screenplay & Scene Management
        database.screenplayDao().insertScene(
            ScreenplaySceneEntity(
                projectId = projectId,
                sceneNumber = 1,
                id = "sc-01",
                sceneTitle = "Frequency Lock",
                intExt = "INT.",
                location = "Sound Studio",
                timeOfDay = "NIGHT",
                characterNamesJson = """["Aarav"]""",
                actionDescription = "Rain streaks down the control room glass.",
                dialoguesJson = """[{"character":"Aarav","line":"Frequency lock achieved."}]""",
                emotionalDirection = "Tense, focused",
                sceneTransition = "CUT TO:"
            )
        )

        // 4. Character Profile & Consistency Data Structure
        database.characterDnaDao().insertCharacter(
            CharacterDnaEntity(
                projectId = projectId,
                characterId = "char-aarav",
                name = "Aarav",
                ageDescription = "29 years old",
                facialAppearance = "Sharp jawline, intense eyes",
                hairstyle = "Messy cropped dark hair",
                clothing = "Weathered navy rain jacket",
                bodyAppearance = "Lean athletic build",
                personality = "Focused, empathetic",
                voiceDescription = "Warm baritone",
                referenceImageUri = "local://char_aarav_anchor",
                consistencyDisclaimer = "Local structured Character DNA profile."
            )
        )

        // 5. World Building Interface Persistence
        database.worldBuildingDao().upsert(
            WorldBuildingEntity(
                projectId = projectId,
                worldName = "Monsoon Megacity 2042",
                worldOverview = "Near-future coastal megacity drenched in endless monsoon.",
                locationAndEnvironmentDescriptions = "Brutalist concrete towers with neon rain shutters.",
                geographyAndClimate = "Coastal monsoon archipelago.",
                historicalBackground = "Built atop flooded 20th-century radio relays.",
                culturalDetails = "Nocturnal radio archivists.",
                architectureAndSetDesign = "Steel rain canopies and analog studio glass.",
                lightingAndAtmosphere = "Sodium-vapor mist and wet asphalt reflections.",
                visualConsistencyInstructions = "Teal rain shadows and warm amber studio tungsten.",
                cameraAndColorNotes = "35mm anamorphic rain reflections.",
                atmosphere = "Humid, moody, reflective",
                genre = "Sci-Fi Drama"
            )
        )

        // 6. Storyboard Editor Shot
        database.storyboardDao().insertShot(
            StoryboardShotEntity(
                projectId = projectId,
                sceneNumber = 1,
                shotNumber = 1,
                id = "shot-01",
                visualDescription = "Aarav adjusts the analog oscilloscope.",
                characterPositioning = "Center-left behind mixing desk",
                cameraAngle = "Eye Level",
                cameraMovement = "Slow Dolly In",
                lighting = "Amber console glow against blue rain window",
                environment = "Analog sound studio",
                imageGenerationPrompt = "Rain-lit studio interior, 35mm anamorphic",
                videoGenerationPrompt = "Slow push-in as oscilloscope waveform locks"
            )
        )

        // 7. Timeline & Editing Clip
        database.editorTimelineDao().insertClip(
            EditorTimelineClip(
                clipId = "clip-01",
                projectId = projectId,
                trackType = EditorTrackType.MAIN_VIDEO,
                title = "Scene 1 Rough Cut",
                filePath = "local://rough_cut_sc01",
                startOffsetMs = 0L,
                durationMs = 6000L,
                sceneNumber = 1,
                shotNumber = 1
            )
        )

        // Verify ALL 7 creative tables persisted cleanly with zero keys & zero network
        assertNotNull(database.movieProjectDao().getProjectById(projectId))
        assertEquals("Monsoon Echoes", database.storyIntelligenceDao().getStory(projectId)?.movieTitle)
        assertEquals(1, database.screenplayDao().getScenesDirect(projectId).size)
        assertEquals(1, database.characterDnaDao().getCharactersDirect(projectId).size)
        assertNotNull(database.worldBuildingDao().getByProjectId(projectId))
        assertEquals(1, database.storyboardDao().getShotsDirect(projectId).size)
        assertEquals(1, database.editorTimelineDao().getClipsForProject(projectId).size)
        assertTrue(database.providerConfigDao().getAllConfigs().isEmpty())
        assertTrue(database.movieProjectDao().observeAllProjects().first().any { it.projectId == projectId })
    }
}
