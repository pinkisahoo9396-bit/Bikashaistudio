package com.example.audio24

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CharacterDnaEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.ScreenplaySceneEntity
import com.example.data.local.VideoAssetVaultEntity
import com.example.video23.BackendHttpResponse
import com.example.video23.ClientAuthTokenProvider
import com.example.video23.SecureBackendConfiguration
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Phase 24 automated verification suite covering:
 * - Room persistence & MIGRATION_16_17
 * - Voice profiles, Hindi/English/Odia languages, character-to-dialogue mapping & version history
 * - Strict voice cloning consent + authorized provider gate
 * - AI Music Composer (8 categories + character motifs) & Sound Design (10 categories + licensed import)
 * - 5-track Audio Timeline operations & real PCM16 WAV bounce/export honesty
 * - Lip-Sync honest status handling (UI preview NEVER claims completed; MOCKED worker verification)
 * - Provider API_NOT_CONFIGURED defaults, Google AI Pro non-assumption disclosure & security/secret protection
 * - Movie workflow integration with Screenplay, Character DNA & Phase 23 Video Vault
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase24AudioEngineTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        tempDir = File(context.cacheDir, "phase24_test_${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        database.close()
        tempDir.deleteRecursively()
    }

    private fun buildDefaultCoordinator(
        gateway: SecureAudioBackendGateway = HttpsSecureAudioBackendGateway(context)
    ): Phase24AudioProductionCoordinator {
        val manager = Phase24AudioProviderManager(
            gateway = gateway,
            adapters = listOf(
                GoogleFirebaseAiAudioAdapter(context, firebaseAppProvider = { null }),
                OpenAiTtsProxyAdapter(),
                ElevenLabsVoiceProxyAdapter(),
                AuthorizedMusicProxyAdapter(),
                AuthorizedLipSyncWorkerAdapter()
            )
        )
        return Phase24AudioProductionCoordinator(context, database, manager)
    }

    @Test
    fun testVoiceProfilePersistenceAndVersionHistory() = runTest {
        val coordinator = buildDefaultCoordinator()
        val projectId = "proj-p24-voice"

        val v1 = coordinator.saveOrUpdateVoiceProfile(
            projectId = projectId,
            characterId = "char-veer",
            characterName = "Veer",
            archetype = VoiceCharacterArchetype.HERO,
            language = AudioLanguage.HINDI,
            defaultEmotion = VoiceEmotion.POWERFUL,
            pitch = 0.92f,
            speakingSpeed = 1.0f,
            timbreDescription = "Deep cinematic baritone",
            preferredProviderId = OpenAiTtsProxyAdapter.PROVIDER_ID,
            changeNote = "Initial Hero profile"
        ).getOrThrow()

        assertEquals(1, v1.currentVersion)
        assertEquals("HERO", v1.archetype)
        assertEquals("HINDI", v1.language)
        assertFalse(v1.isApproved)

        val v2 = coordinator.saveOrUpdateVoiceProfile(
            projectId = projectId,
            characterId = "char-veer",
            characterName = "Veer",
            archetype = VoiceCharacterArchetype.HERO,
            language = AudioLanguage.HINDI,
            defaultEmotion = VoiceEmotion.SERIOUS,
            pitch = 0.90f,
            speakingSpeed = 0.96f,
            timbreDescription = "Deep intense baritone",
            preferredProviderId = OpenAiTtsProxyAdapter.PROVIDER_ID,
            changeNote = "Tuned for climax scene"
        ).getOrThrow()

        assertEquals(v1.profileId, v2.profileId)
        assertEquals(2, v2.currentVersion)

        val approved = coordinator.approveVoiceProfile(v2.profileId).getOrThrow()
        assertTrue(approved.isApproved)
        assertEquals(3, approved.currentVersion)

        val history = coordinator.getVoiceProfileVersionHistory(v2.profileId)
        assertEquals(3, history.size)
        assertEquals(listOf(3, 2, 1), history.map { it.versionNumber })
        assertTrue(history.first().isApprovedSnapshot)
    }

    @Test
    fun testHindiEnglishOdiaLanguageSelectionAndDialogueMapping() = runTest {
        val coordinator = buildDefaultCoordinator()
        val projectId = "proj-p24-langs"

        assertEquals(listOf("hi-IN", "en-US", "or-IN"), AudioLanguage.entries.map { it.bcp47Tag })
        assertEquals(7, VoiceEmotion.entries.size)
        assertEquals(4, VoiceCharacterArchetype.entries.size)

        val heroProfile = coordinator.saveOrUpdateVoiceProfile(
            projectId = projectId,
            characterId = "char-hero",
            characterName = "Aarav",
            archetype = VoiceCharacterArchetype.HERO,
            language = AudioLanguage.HINDI,
            defaultEmotion = VoiceEmotion.POWERFUL,
            pitch = 0.94f,
            speakingSpeed = 1.0f,
            timbreDescription = "Commanding",
            preferredProviderId = GoogleFirebaseAiAudioAdapter.PROVIDER_ID
        ).getOrThrow()
        val approved = coordinator.approveVoiceProfile(heroProfile.profileId).getOrThrow()

        val hiLine = coordinator.saveDialogueMapping(
            projectId = projectId,
            sceneNumber = 1,
            profileId = approved.profileId,
            language = AudioLanguage.HINDI,
            emotion = VoiceEmotion.POWERFUL,
            dialogueText = "हम इस शहर को अंधेरे से बचाएंगे।"
        ).getOrThrow()

        val enLine = coordinator.saveDialogueMapping(
            projectId = projectId,
            sceneNumber = 2,
            profileId = approved.profileId,
            language = AudioLanguage.ENGLISH,
            emotion = VoiceEmotion.SERIOUS,
            dialogueText = "Stand ready, the storm arrives at midnight."
        ).getOrThrow()

        val orLine = coordinator.saveDialogueMapping(
            projectId = projectId,
            sceneNumber = 3,
            profileId = approved.profileId,
            language = AudioLanguage.ODIA,
            emotion = VoiceEmotion.SAD,
            dialogueText = "ଆମେ ସତ୍ୟ ପାଇଁ ଲଢ଼ିବୁ।"
        ).getOrThrow()

        assertEquals("HINDI", hiLine.language)
        assertEquals("ENGLISH", enLine.language)
        assertEquals("ODIA", orLine.language)
        assertEquals(approved.currentVersion, hiLine.voiceProfileVersion)
        assertEquals(approved.currentVersion, enLine.voiceProfileVersion)
        assertEquals(approved.currentVersion, orLine.voiceProfileVersion)
        assertEquals("NO_AUDIO_YET", hiLine.audioStatus)

        // Export MUST be blocked when no verified audio file exists on disk
        val blockedExport = coordinator.exportDialogueAudio(hiLine.mappingId)
        assertFalse(blockedExport.success)
        assertTrue(blockedExport.message.contains("no verified audio data", ignoreCase = true))
    }

    @Test
    fun testVoiceCloningStrictConsentAndProviderGate() = runTest {
        val unconfiguredCoordinator = buildDefaultCoordinator()
        val profile = unconfiguredCoordinator.saveOrUpdateVoiceProfile(
            projectId = "proj-clone",
            characterId = "char-villain",
            characterName = "Raghav",
            archetype = VoiceCharacterArchetype.VILLAIN,
            language = AudioLanguage.HINDI,
            defaultEmotion = VoiceEmotion.ANGRY,
            pitch = 0.85f,
            speakingSpeed = 0.94f,
            timbreDescription = "Gravelly villain tone",
            preferredProviderId = ElevenLabsVoiceProxyAdapter.PROVIDER_ID
        ).getOrThrow()

        // 1. Blocked when explicit consent is missing
        val missingConsent = unconfiguredCoordinator.configureAuthorizedVoiceCloningConsent(
            profileId = profile.profileId,
            providerId = ElevenLabsVoiceProxyAdapter.PROVIDER_ID,
            voiceOwnerName = "Actor Name",
            consentStatement = "I grant written permission.",
            explicitConsentConfirmed = false
        )
        assertTrue(missingConsent.isFailure)

        // 2. Blocked when provider does NOT support voice cloning (OpenAI TTS)
        val unsupportedProvider = unconfiguredCoordinator.configureAuthorizedVoiceCloningConsent(
            profileId = profile.profileId,
            providerId = OpenAiTtsProxyAdapter.PROVIDER_ID,
            voiceOwnerName = "Actor Name",
            consentStatement = "I explicitly authorize my voice sample for this film.",
            explicitConsentConfirmed = true
        )
        assertTrue(unsupportedProvider.isFailure)
        assertTrue(unsupportedProvider.exceptionOrNull()?.message.orEmpty().contains("does not support", ignoreCase = true))

        // 3. Blocked when ElevenLabs is API_NOT_CONFIGURED
        val unconfigured = unconfiguredCoordinator.configureAuthorizedVoiceCloningConsent(
            profileId = profile.profileId,
            providerId = ElevenLabsVoiceProxyAdapter.PROVIDER_ID,
            voiceOwnerName = "Actor Name",
            consentStatement = "I explicitly authorize my voice sample for this film.",
            explicitConsentConfirmed = true
        )
        assertTrue(unconfigured.isFailure)
        assertTrue(unconfigured.exceptionOrNull()?.message.orEmpty().contains("API NOT CONFIGURED", ignoreCase = true))

        // 4. MOCKED authorized ElevenLabs backend reporting READY allows consent recording
        val mockedReadyGateway = createMockedHttpsGateway { req ->
            if (req.url.encodedPath.endsWith("/v1/audio/providers/elevenlabs_voice/status")) {
                jsonResponse(req, 200, """{"status":"READY","message":"MOCKED ElevenLabs authorized"}""")
            } else {
                jsonResponse(req, 404, """{"error":"Not found"}""")
            }
        }
        val mockedCoordinator = buildDefaultCoordinator(mockedReadyGateway)
        val allowed = mockedCoordinator.configureAuthorizedVoiceCloningConsent(
            profileId = profile.profileId,
            providerId = ElevenLabsVoiceProxyAdapter.PROVIDER_ID,
            voiceOwnerName = "Vikram Dev",
            consentStatement = "I own this voice recording and consent to authorized studio use.",
            explicitConsentConfirmed = true
        )
        assertTrue(allowed.isSuccess)
        val updated = allowed.getOrThrow()
        assertTrue(updated.voiceCloningConsentGranted)
        assertEquals("Vikram Dev", updated.voiceCloningOwnerName)
        assertEquals(ElevenLabsVoiceProxyAdapter.PROVIDER_ID, updated.voiceCloningAuthorizedProviderId)
    }

    @Test
    fun testAiMusicComposerAndRecurringCharacterMotifs() = runTest {
        val coordinator = buildDefaultCoordinator()
        val projectId = "proj-music"

        assertEquals(
            setOf("ACTION", "SUSPENSE", "HORROR", "ROMANCE", "EMOTIONAL", "COMEDY", "THRILLER", "PATRIOTIC"),
            CinematicMusicCategory.entries.map { it.name }.toSet()
        )

        val plan = coordinator.saveSceneMusicPlan(
            projectId = projectId,
            sceneNumber = 2,
            title = "Climax Chase Score",
            category = CinematicMusicCategory.THRILLER,
            durationSeconds = 45,
            intensity = 0.88f,
            tempoBpm = 128,
            moodPrompt = "Relentless synth pulse with tabla and dark strings",
            instrumentationNotes = "Tabla, sub-bass, dark strings"
        ).getOrThrow()

        assertEquals("THRILLER", plan.category)
        assertEquals("PLANNED_LOCAL", plan.status)
        assertNull(plan.audioFilePath)

        val motif = coordinator.saveCharacterMusicalMotif(
            projectId = projectId,
            characterId = "char-hero",
            characterName = "Aarav",
            themeTitle = "Aarav's Rising Bansuri",
            category = CinematicMusicCategory.PATRIOTIC,
            leadInstrument = "Bansuri + Brass",
            keySignature = "D Minor",
            recurringScenesCsv = "1, 4, 8",
            motifNotes = "Returns whenever Aarav stands up against corruption"
        ).getOrThrow()

        assertEquals("Aarav's Rising Bansuri", motif.themeTitle)
        assertEquals("1, 4, 8", motif.recurringScenesCsv)

        // Attach a verified licensed WAV asset to the music plan
        val validWav = writeValidPcm16Wav(File(tempDir, "licensed_score.wav"), durationMs = 1000)
        val attached = coordinator.attachLicensedMusicToPlan(
            planId = plan.planId,
            sourceUri = Uri.fromFile(validWav),
            licenseAttribution = "CC-BY Licensed Studio Score"
        ).getOrThrow()
        assertEquals("IMPORTED_VERIFIED", attached.status)
        assertNotNull(attached.audioFilePath)
        assertTrue(File(attached.audioFilePath!!).exists())
    }

    @Test
    fun testSoundDesignAll10CategoriesAndLicensedImportValidation() = runTest {
        val coordinator = buildDefaultCoordinator()
        val projectId = "proj-sfx"

        assertEquals(
            setOf(
                "FOOTSTEPS", "PUNCHES", "FIGHTING", "EXPLOSIONS", "VEHICLES",
                "RAIN", "THUNDER", "WIND", "NATURE", "ENVIRONMENT"
            ),
            SoundEffectCategory.entries.map { it.name }.toSet()
        )

        val cue = coordinator.saveSoundDesignCue(
            projectId = projectId,
            sceneNumber = 1,
            category = SoundEffectCategory.THUNDER,
            title = "Distant Monsoon Crack",
            isAmbience = true,
            placementStartMs = 1500L,
            durationMs = 8000L,
            volume = 0.75f
        ).getOrThrow()
        assertNull(cue.importedAudioPath)

        // Reject forged text file masquerading as .wav
        val forgedFile = File(tempDir, "fake_thunder.wav").apply { writeText("NOT REAL AUDIO BYTES") }
        val rejected = coordinator.importLicensedAssetForSoundCue(
            cueId = cue.cueId,
            sourceUri = Uri.fromFile(forgedFile),
            licenseAttribution = "Invalid"
        )
        assertTrue(rejected.isFailure)
        assertTrue(rejected.exceptionOrNull()?.message.orEmpty().contains("not a valid", ignoreCase = true))

        // Accept genuine RIFF/WAVE PCM16 asset
        val realWav = writeValidPcm16Wav(File(tempDir, "real_thunder.wav"), durationMs = 1200)
        val imported = coordinator.importLicensedAssetForSoundCue(
            cueId = cue.cueId,
            sourceUri = Uri.fromFile(realWav),
            licenseAttribution = "Freesound CC0"
        ).getOrThrow()

        assertEquals("WAV", imported.verifiedAudioFormat)
        assertNotNull(imported.importedAudioPath)
        assertTrue(File(imported.importedAudioPath!!).exists())

        val updatedControls = coordinator.updateSoundCueControls(
            cueId = cue.cueId,
            placementStartMs = 2400L,
            volume = 0.55f,
            isMuted = true
        ).getOrThrow()
        assertEquals(2400L, updatedControls.placementStartMs)
        assertEquals(0.55f, updatedControls.volume, 0.001f)
        assertTrue(updatedControls.isMuted)
    }

    @Test
    fun testMultiTrackAudioTimelineOperationsAndHonestWavExport() = runTest {
        val coordinator = buildDefaultCoordinator()
        val projectId = "proj-timeline"

        assertEquals(5, AudioTrackType.entries.size)
        assertEquals(
            setOf("DIALOGUE", "BACKGROUND_MUSIC", "SOUND_EFFECTS", "AMBIENT_SOUND", "LIP_SYNC_TIMING"),
            AudioTrackType.entries.map { it.name }.toSet()
        )

        // Adding a clip without real audio file must NOT allow WAV export
        val emptyClip = coordinator.addTimelineClip(
            projectId = projectId,
            sceneNumber = 1,
            trackType = AudioTrackType.LIP_SYNC_TIMING,
            title = "Lip-Sync Timing Marker",
            sourceAudioPath = null,
            startOffsetMs = 0L,
            durationMs = 3000L
        ).getOrThrow()

        val blockedExport = coordinator.exportMultiTrackTimelineWav(projectId, 1, "Master_Empty")
        assertFalse(blockedExport.success)
        assertTrue(blockedExport.message.contains("Export blocked", ignoreCase = true))

        // Edit trim, position, volume, mute & video sync offset
        val edited = coordinator.updateTimelineClip(
            clipId = emptyClip.clipId,
            startOffsetMs = 500L,
            trimStartMs = 200L,
            trimEndMs = 2200L,
            volume = 0.85f,
            isMuted = true,
            videoSyncOffsetMs = -120L
        ).getOrThrow()
        assertEquals(500L, edited.startOffsetMs)
        assertEquals(2000L, edited.durationMs)
        assertEquals(0.85f, edited.volume, 0.001f)
        assertTrue(edited.isMuted)
        assertEquals(-120L, edited.videoSyncOffsetMs)

        // Add two verified PCM16 WAV clips (Dialogue + Ambience) and bounce a real stereo WAV master
        val dlgWav = writeValidPcm16Wav(File(tempDir, "dlg_mix.wav"), durationMs = 750)
        val ambWav = writeValidPcm16Wav(File(tempDir, "amb_mix.wav"), durationMs = 900)

        coordinator.addTimelineClip(
            projectId = projectId,
            sceneNumber = 1,
            trackType = AudioTrackType.DIALOGUE,
            title = "Hero Dialogue WAV",
            sourceAudioPath = dlgWav.absolutePath,
            startOffsetMs = 0L,
            durationMs = 750L,
            volume = 1.0f
        ).getOrThrow()
        coordinator.addTimelineClip(
            projectId = projectId,
            sceneNumber = 1,
            trackType = AudioTrackType.AMBIENT_SOUND,
            title = "Rain Ambience WAV",
            sourceAudioPath = ambWav.absolutePath,
            startOffsetMs = 100L,
            durationMs = 900L,
            volume = 0.5f
        ).getOrThrow()

        val exported = coordinator.exportMultiTrackTimelineWav(projectId, 1, "Scene1_Master")
        assertTrue("Expected real stereo WAV export to succeed: ${exported.message}", exported.success)
        assertTrue(exported.fileSizeBytes > 44L)
    }

    @Test
    fun testLipSyncHonestStatusAndMockedWorkerVerification() = runTest {
        val voiceWav = writeValidPcm16Wav(File(tempDir, "ls_voice.wav"), durationMs = 1000)
        val sceneMp4 = writeMinimalValidMp4(File(tempDir, "ls_scene.mp4"))

        // 1. Unconfigured backend -> AWAITING_PROVIDER_CONFIG (NEVER claims completed)
        val unconfiguredCoord = buildDefaultCoordinator()
        val unconfiguredSession = unconfiguredCoord.createOrUpdateLipSyncSession(
            projectId = "proj-ls",
            sceneNumber = 1,
            characterId = "char-hero",
            characterName = "Aarav",
            dialogueMappingId = "dlg-1",
            voiceAudioPath = voiceWav.absolutePath,
            sceneVideoPath = sceneMp4.absolutePath,
            linkedVideoAssetId = "vid-1",
            dialogueStartMs = 200L,
            dialogueDurationMs = 1500L,
            avOffsetMs = 40L
        ).getOrThrow()

        assertEquals(LipSyncStatus.AWAITING_PROVIDER_CONFIG.name, unconfiguredSession.status)
        assertNull(unconfiguredSession.outputVideoPath)
        assertTrue(unconfiguredSession.statusDetail.contains("API NOT CONFIGURED"))

        // Timing preview nudge MUST NOT mark completed
        val nudged = unconfiguredCoord.updateLipSyncTimingPreview(
            sessionId = unconfiguredSession.sessionId,
            dialogueStartMs = 350L,
            avOffsetMs = -60L
        ).getOrThrow()
        assertFalse(nudged.status == LipSyncStatus.COMPLETED_VERIFIED.name)
        assertEquals(-60L, nudged.avOffsetMs)

        // 2. MOCKED Lip-Sync Worker returning forged (non-MP4) bytes -> REJECTED
        val forgedWorkerGateway = createMockedHttpsGateway { req ->
            when {
                req.url.encodedPath.endsWith("/status") ->
                    jsonResponse(req, 200, """{"status":"READY","message":"MOCKED worker ready"}""")
                req.url.encodedPath.endsWith("/submit") ->
                    jsonResponse(req, 200, """{"jobId":"ls-job-bad","status":"QUEUED"}""")
                req.url.encodedPath.endsWith("/poll") ->
                    jsonResponse(req, 200, """{"status":"COMPLETED","outputUrl":"https://audio-proxy.bikashstudio.test/outputs/bad.mp4"}""")
                req.url.encodedPath.endsWith("/outputs/bad.mp4") ->
                    binaryResponse(req, 200, "video/mp4", "NOT_AN_MP4".toByteArray())
                else -> jsonResponse(req, 404, """{"error":"unexpected"}""")
            }
        }
        val forgedCoord = buildDefaultCoordinator(forgedWorkerGateway)
        val previewSession = forgedCoord.createOrUpdateLipSyncSession(
            projectId = "proj-ls-mock",
            sceneNumber = 1,
            characterId = "char-hero",
            characterName = "Aarav",
            dialogueMappingId = "dlg-1",
            voiceAudioPath = voiceWav.absolutePath,
            sceneVideoPath = sceneMp4.absolutePath,
            linkedVideoAssetId = "vid-1",
            dialogueStartMs = 0L,
            dialogueDurationMs = 1000L,
            avOffsetMs = 0L
        ).getOrThrow()
        assertEquals(LipSyncStatus.PREVIEW_TIMING_ONLY.name, previewSession.status)

        val badPending = forgedCoord.preparePaidCloudJob(
            jobType = Phase24AudioJobType.LIP_SYNC_PROCESSING,
            providerId = AuthorizedLipSyncWorkerAdapter.PROVIDER_ID,
            targetEntityId = previewSession.sessionId,
            sceneNumber = 1
        ).getOrThrow()
        val badJob = forgedCoord.executeApprovedPaidCloudJob(badPending, userApprovedPaid = true).getOrThrow()
        val badPoll = forgedCoord.pollAudioJob(badJob.jobId)
        assertTrue("Forged non-MP4 must fail container verification", badPoll.isFailure)

        // 3. MOCKED Lip-Sync Worker returning verified ftyp MP4 -> COMPLETED_VERIFIED
        val validMp4Bytes = sceneMp4.readBytes()
        val validWorkerGateway = createMockedHttpsGateway { req ->
            when {
                req.url.encodedPath.endsWith("/status") ->
                    jsonResponse(req, 200, """{"status":"READY","message":"MOCKED worker ready"}""")
                req.url.encodedPath.endsWith("/submit") ->
                    jsonResponse(req, 200, """{"jobId":"ls-job-ok","status":"QUEUED"}""")
                req.url.encodedPath.endsWith("/poll") ->
                    jsonResponse(req, 200, """{"status":"COMPLETED","outputUrl":"https://audio-proxy.bikashstudio.test/outputs/good.mp4"}""")
                req.url.encodedPath.endsWith("/outputs/good.mp4") ->
                    binaryResponse(req, 200, "video/mp4", validMp4Bytes)
                else -> jsonResponse(req, 404, """{"error":"unexpected"}""")
            }
        }
        val validCoord = buildDefaultCoordinator(validWorkerGateway)
        val okPending = validCoord.preparePaidCloudJob(
            jobType = Phase24AudioJobType.LIP_SYNC_PROCESSING,
            providerId = AuthorizedLipSyncWorkerAdapter.PROVIDER_ID,
            targetEntityId = previewSession.sessionId,
            sceneNumber = 1
        ).getOrThrow()
        val okJob = validCoord.executeApprovedPaidCloudJob(okPending, userApprovedPaid = true).getOrThrow()
        val okPoll = validCoord.pollAudioJob(okJob.jobId).getOrThrow()
        assertEquals(Phase24JobStatus.COMPLETED.name, okPoll.status)
        assertNotNull(okPoll.outputFilePath)
        assertTrue(File(okPoll.outputFilePath!!).exists())

        val verifiedSession = database.phase24LipSyncSessionDao().getSessionById(previewSession.sessionId)!!
        assertEquals(LipSyncStatus.COMPLETED_VERIFIED.name, verifiedSession.status)
        assertEquals(okPoll.outputFilePath, verifiedSession.outputVideoPath)
    }

    @Test
    fun testProvidersReportApiNotConfiguredByDefaultAndGoogleAiProDisclosure() = runTest {
        val coordinator = buildDefaultCoordinator()
        val reports = coordinator.providerManager.checkAllProviders()
        assertEquals(5, reports.size)

        val proxyIds = setOf(
            OpenAiTtsProxyAdapter.PROVIDER_ID,
            ElevenLabsVoiceProxyAdapter.PROVIDER_ID,
            AuthorizedMusicProxyAdapter.PROVIDER_ID,
            AuthorizedLipSyncWorkerAdapter.PROVIDER_ID
        )
        reports.filter { it.providerId in proxyIds }.forEach { report ->
            assertEquals("Expected ${report.providerId} to be API_NOT_CONFIGURED", AudioProviderStatus.API_NOT_CONFIGURED, report.status)
            assertTrue(report.requiresTrustedBackendProxy)
        }

        val googleReport = reports.first { it.providerId == GoogleFirebaseAiAudioAdapter.PROVIDER_ID }
        assertTrue(
            googleReport.officialDocumentationNote.contains("Google AI Pro", ignoreCase = true) &&
                googleReport.officialDocumentationNote.contains("NOT", ignoreCase = true)
        )

        // Attempting to prepare a paid job for an unconfigured provider MUST fail with API NOT CONFIGURED
        val plan = coordinator.saveSceneMusicPlan(
            projectId = "proj-unconf",
            sceneNumber = 1,
            title = "Action Track",
            category = CinematicMusicCategory.ACTION,
            durationSeconds = 30,
            intensity = 0.8f,
            tempoBpm = 135,
            moodPrompt = "Orchestral drums",
            instrumentationNotes = "Taiko + brass"
        ).getOrThrow()

        val blocked = coordinator.preparePaidCloudJob(
            jobType = Phase24AudioJobType.MUSIC_GENERATION,
            providerId = AuthorizedMusicProxyAdapter.PROVIDER_ID,
            targetEntityId = plan.planId,
            sceneNumber = 1
        )
        assertTrue(blocked.isFailure)
        assertTrue(blocked.exceptionOrNull()?.message.orEmpty().contains("API NOT CONFIGURED"))
    }

    @Test
    fun testSecurityUrlValidationHeaderStrippingRateLimitAndPaidApprovalGate() = runTest {
        var now = 1_000_000L
        val gateway = HttpsSecureAudioBackendGateway(
            context = context,
            initialConfig = SecureBackendConfiguration(
                backendBaseUrl = "",
                requireFirebaseAuth = true,
                requireAppCheck = true,
                maxRequestsPerMinute = 2
            ),
            clockMs = { now }
        )

        // Reject unsafe URLs (HTTP, loopback, RFC1918, metadata, placeholders)
        val unsafeUrls = listOf(
            "http://api.bikashstudio.com",
            "https://localhost:8443",
            "https://127.0.0.1/proxy",
            "https://10.0.0.5/proxy",
            "https://192.168.1.20/proxy",
            "https://169.254.169.254/latest/meta-data",
            "https://your-backend.example.com"
        )
        unsafeUrls.forEach { bad ->
            assertNotNull("Expected unsafe URL '$bad' to be rejected", gateway.validateBackendUrl(bad))
        }
        assertNull(gateway.validateBackendUrl("https://audio-proxy.bikashcinema.app"))

        // Forbidden secret headers MUST be stripped
        val filtered = HttpsSecureAudioBackendGateway.filterSafeNonSecretHeaders(
            mapOf(
                "Authorization" to "Bearer sk-secret",
                "X-API-Key" to "secret-1",
                "xi-api-key" to "eleven-secret",
                "X-Goog-Api-Key" to "google-secret",
                "OpenAI-API-Key" to "openai-secret",
                "X-Cinema-Trace" to "trace-ok"
            )
        )
        assertEquals(mapOf("X-Cinema-Trace" to "trace-ok"), filtered)

        // Rate limit enforces maxRequestsPerMinute = 2
        assertTrue(gateway.checkRateLimit())
        assertTrue(gateway.checkRateLimit())
        assertFalse(gateway.checkRateLimit())
        now += 61_000L
        assertTrue(gateway.checkRateLimit())

        // Paid cloud job MUST be blocked when userApprovedPaid == false
        val mockedGateway = createMockedHttpsGateway { req ->
            jsonResponse(req, 200, """{"status":"READY","jobId":"should-not-run"}""")
        }
        val coordinator = buildDefaultCoordinator(mockedGateway)
        val plan = coordinator.saveSceneMusicPlan(
            projectId = "proj-sec",
            sceneNumber = 1,
            title = "Suspense Score",
            category = CinematicMusicCategory.SUSPENSE,
            durationSeconds = 20,
            intensity = 0.7f,
            tempoBpm = 90,
            moodPrompt = "Subtle tense strings",
            instrumentationNotes = "Strings"
        ).getOrThrow()
        val pending = coordinator.preparePaidCloudJob(
            jobType = Phase24AudioJobType.MUSIC_GENERATION,
            providerId = AuthorizedMusicProxyAdapter.PROVIDER_ID,
            targetEntityId = plan.planId,
            sceneNumber = 1
        ).getOrThrow()
        val unapproved = coordinator.executeApprovedPaidCloudJob(pending, userApprovedPaid = false)
        assertTrue(unapproved.isFailure)
        assertTrue(unapproved.exceptionOrNull()?.message.orEmpty().contains("approval", ignoreCase = true))
    }

    @Test
    fun testMovieWorkflowIntegrationPreparesSceneAudioPlansFromRoom() = runTest {
        val projectId = "proj-workflow-24"
        database.screenplayDao().insertAll(
            listOf(
                ScreenplaySceneEntity(
                    projectId = projectId,
                    sceneNumber = 1,
                    id = "sc-1",
                    sceneTitle = "Monsoon Station Arrival",
                    intExt = "EXT",
                    location = "HOWRAH STATION",
                    timeOfDay = "NIGHT",
                    characterNamesJson = """["Meera"]""",
                    actionDescription = "Rain pours across platform 9.",
                    dialoguesJson = "[]",
                    emotionalDirection = "Tense anticipation",
                    sceneTransition = "CUT TO:"
                )
            )
        )
        database.characterDnaDao().insertCharacter(
            CharacterDnaEntity(
                projectId = projectId,
                characterId = "char-meera",
                name = "Meera",
                ageDescription = "Late 20s",
                facialAppearance = "Expressive eyes",
                hairstyle = "Braided",
                clothing = "Mustard shawl",
                bodyAppearance = "Graceful posture",
                personality = "Courageous",
                voiceDescription = "Warm melodic Hindi timbre",
                referenceImageUri = null,
                consistencyDisclaimer = "Character DNA reference"
            )
        )
        database.videoAssetVaultDao().upsertAsset(
            VideoAssetVaultEntity(
                assetId = "vid-s1",
                projectId = projectId,
                sceneId = "sc-1",
                sceneNumber = 1,
                jobId = "vjob-1",
                title = "Scene 1 Master Clip",
                filePath = "/tmp/scene1.mp4",
                thumbnailPath = null,
                remoteSourceUrl = null,
                providerId = "google_veo",
                modelId = "veo-3.1-generate-preview",
                generationKind = "TEXT_TO_VIDEO",
                durationSeconds = 8,
                resolution = "1080p",
                aspectRatio = "16:9",
                fileSizeBytes = 1024L,
                promptVersion = 1,
                compiledPrompt = "Rainy station arrival",
                characterIdsJson = "[]",
                characterReferenceMappingJson = "[]",
                approvalStatus = "APPROVED",
                isAddedToTimeline = true,
                versionNumber = 1,
                parentAssetId = null
            )
        )

        val coordinator = buildDefaultCoordinator()
        val created = coordinator.prepareSceneAudioPlansFromMovieWorkflow(projectId)
        assertEquals(1, created)

        val profiles = database.phase24VoiceProfileDao().getProfiles(projectId)
        assertEquals(1, profiles.size)
        assertEquals("Meera", profiles.first().characterName)

        val plans = coordinator.buildSceneAudioProductionPlans(projectId)
        assertEquals(1, plans.size)
        val scene1 = plans.first()
        assertEquals("Monsoon Station Arrival", scene1.sceneTitle)
        assertEquals("vid-s1", scene1.linkedVideoAssetId)
        assertTrue(scene1.editorLinked)
        assertEquals("EMOTIONAL", scene1.musicPlanCategory)
        assertEquals(1, scene1.soundCuesCount)
        assertFalse("Should not claim music audio exists without real asset", scene1.musicAudioReady)
        assertEquals(LipSyncStatus.AWAITING_PROVIDER_CONFIG, scene1.lipSyncStatus)
    }

    @Test
    fun testRoomMigration16To17CreatesAllNinePhase24Tables() {
        val dbFile = File(tempDir, "migration_16_17_test.db")
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbFile.absolutePath)
            .callback(object : SupportSQLiteOpenHelper.Callback(16) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    // Minimal v16 schema marker
                    db.execSQL("CREATE TABLE IF NOT EXISTS `phase23_backend_config` (`configId` TEXT NOT NULL PRIMARY KEY, `backendBaseUrl` TEXT NOT NULL, `requireFirebaseAuth` INTEGER NOT NULL, `requireAppCheck` INTEGER NOT NULL, `rateLimitPerMinute` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val writable = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_16_17.migrate(writable)

        val expectedTables = listOf(
            "phase24_voice_profiles",
            "phase24_voice_profile_versions",
            "phase24_dialogue_mappings",
            "phase24_music_plans",
            "phase24_character_motifs",
            "phase24_sound_cues",
            "phase24_lipsync_sessions",
            "phase24_audio_timeline_clips",
            "phase24_audio_jobs"
        )
        expectedTables.forEach { table ->
            val cursor = writable.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            val exists = cursor.use { it.moveToFirst() }
            assertTrue("Expected table '$table' to be created by MIGRATION_16_17", exists)
        }
        helper.close()
    }

    // --- Helpers ---
    private fun createMockedHttpsGateway(
        handler: (okhttp3.Request) -> Response
    ): HttpsSecureAudioBackendGateway {
        val client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain -> handler(chain.request()) })
            .build()
        val fakeTokenProvider = object : ClientAuthTokenProvider {
            override fun isUserSignedIn(): Boolean = true
            override suspend fun fetchFirebaseIdToken(): String = "mock-firebase-id-token"
            override suspend fun fetchAppCheckToken(): String = "mock-app-check-token"
        }
        return HttpsSecureAudioBackendGateway(
            context = context,
            initialConfig = SecureBackendConfiguration(
                backendBaseUrl = "https://audio-proxy.bikashstudio.test",
                requireFirebaseAuth = true,
                requireAppCheck = true,
                maxRequestsPerMinute = 30
            ),
            tokenProvider = fakeTokenProvider,
            httpClient = client
        )
    }

    private fun jsonResponse(request: okhttp3.Request, code: Int, json: String): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code in 200..299) "OK" else "Error")
            .body(json.toResponseBody("application/json".toMediaType()))
            .build()

    private fun binaryResponse(request: okhttp3.Request, code: Int, mime: String, bytes: ByteArray): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body(bytes.toResponseBody(mime.toMediaType()))
            .build()

    private fun writeValidPcm16Wav(file: File, sampleRate: Int = 16000, durationMs: Int = 500): File {
        val numSamples = (sampleRate * durationMs) / 1000
        val dataSize = numSamples * 2 // mono 16-bit PCM
        val out = ByteArrayOutputStream(44 + dataSize)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
        }
        out.write(header.array())
        val pcm = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until numSamples) {
            val sample = (kotlin.math.sin(2.0 * Math.PI * 440.0 * i / sampleRate) * 12000).toInt().toShort()
            pcm.putShort(sample)
        }
        out.write(pcm.array())
        file.writeBytes(out.toByteArray())
        return file
    }

    private fun writeMinimalValidMp4(file: File): File {
        // Minimal valid ISO-BMFF ftyp box header (>= 24 bytes) verified by HttpsSecureVideoBackendGateway.isValidMp4Container
        val bytes = byteArrayOf(
            0x00, 0x00, 0x00, 0x18,
            'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(),
            'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            0x00, 0x00, 0x02, 0x00,
            'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            'm'.code.toByte(), 'p'.code.toByte(), '4'.code.toByte(), '1'.code.toByte(),
            0x00, 0x00, 0x00, 0x08,
            'm'.code.toByte(), 'd'.code.toByte(), 'a'.code.toByte(), 't'.code.toByte()
        )
        file.writeBytes(bytes)
        return file
    }

    private companion object {
        val EMOTIONAL_FALLBACK_CHECK = Unit
    }
}
