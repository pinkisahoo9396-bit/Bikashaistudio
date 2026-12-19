package com.example

import android.content.Context
import android.util.Base64
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.ApiUsageTracker
import com.example.ai.BudgetProtectionConfig
import com.example.ai.CinemaGeminiAiService
import com.example.ai.providers.*
import com.example.character14.SupremeCharacterConsistencyEngine
import com.example.data.local.*
import com.example.data.models.ImageGenerationRequest
import com.example.data.models.ProviderGenerationResult
import com.example.data.models.VideoGenerationRequest
import com.example.director.IntelligentProviderRouter
import com.example.ecosystem.*
import com.example.engines.EngineController
import com.example.music17.AudioDspAndExportService
import com.example.music17.MusicCategoryPreset
import com.example.music17.MusicGenerationRequest
import com.example.music17.MusicAndSoundDesignEngine
import com.example.music17.SfxTypePreset
import com.example.service.CinemaNotificationManager
import com.example.util.ProviderSecretVault
import com.example.voice16.*
import com.example.testing.FirebaseTestIsolation
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveAiProviderControlCenterTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var controlCenter: AiProviderControlCenter

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        context.getSharedPreferences("adya_provider_control_center", Context.MODE_PRIVATE).edit().clear().commit()
        ApiUsageTracker.getInstance().clearDuplicateHistory()
        ApiUsageTracker.getInstance().updateBudgetConfig(
            BudgetProtectionConfig(
                monthlyBudgetUsd = 50.0,
                dailyRequestLimit = 200,
                requireUserApprovalForPaidCloud = true,
                duplicateWindowMs = 60_000L
            )
        )
        controlCenter = AiProviderControlCenter(context, database.providerConfigDao())
    }

    @After
    fun tearDown() {
        BackendProxyHttpTransport.overrideClientForTesting(null)
        database.close()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    @Test
    fun allSixCategoriesAndStatusesAndSecretEncryptionWorkEndToEnd() = runBlocking {
        val initial = controlCenter.refreshCatalog()
        assertEquals(6, ProviderCategory.entries.size)
        ProviderCategory.entries.forEach { cat ->
            assertTrue("Category ${cat.name} must have entries", initial.any { it.category == cat })
        }

        // Unconfigured cloud video provider starts NOT_CONFIGURED
        val veoInitial = initial.first { it.providerId == "google-veo" }
        assertEquals(LiveProviderStatus.NOT_CONFIGURED, veoInitial.status)
        assertFalse(veoInitial.hasEncryptedCredential)

        // Saving invalid HTTP (non-HTTPS) endpoint must fail security check
        val badScheme = controlCenter.saveProviderCredentials(
            providerId = "google-veo",
            rawApiKey = "test-bearer-secret-998877",
            endpointUrl = "http://insecure.local/veo"
        )
        assertTrue(badScheme.isFailure)

        // Save encrypted credential + HTTPS endpoint
        val saved = controlCenter.saveProviderCredentials(
            providerId = "google-veo",
            rawApiKey = "test-bearer-secret-998877",
            endpointUrl = "https://veo-proxy.example.internal/generate"
        )
        assertTrue(saved.isSuccess)

        // Verify Room SQLite stores reference token only (zero plaintext secret)
        val storedEntity = database.providerConfigDao().getConfig("google-veo")!!
        assertFalse(storedEntity.apiKey.contains("998877"))
        assertTrue(ProviderSecretVault.isReferenceToken(storedEntity.apiKey))
        assertEquals("test-bearer-secret-998877", ProviderSecretVault.resolveSecret(context, database.providerConfigDao(), "google-veo"))

        // Custom provider & category default switching
        val customRes = controlCenter.addCustomProvider(
            name = "Custom Vertex Cinema",
            category = ProviderCategory.VIDEO,
            engineModel = "veo-custom-v2",
            endpointUrl = "https://custom-video.example.internal/render",
            rawApiKey = "custom-secret-abc123"
        )
        assertTrue(customRes.isSuccess)
        val customEntry = customRes.getOrThrow()
        controlCenter.setDefaultProviderForCategory(ProviderCategory.VIDEO, customEntry.providerId)
        assertEquals(customEntry.providerId, controlCenter.getDefaultProviderId(ProviderCategory.VIDEO))

        // Toggle disable -> UNAVAILABLE
        controlCenter.setProviderEnabled(customEntry.providerId, false)
        val afterDisable = controlCenter.refreshCatalog().first { it.providerId == customEntry.providerId }
        assertEquals(LiveProviderStatus.UNAVAILABLE, afterDisable.status)

        // Remove credentials -> deleted from Keystore & Room
        controlCenter.removeProviderConfig("google-veo")
        val afterRemove = controlCenter.refreshCatalog().first { it.providerId == "google-veo" }
        assertEquals(LiveProviderStatus.NOT_CONFIGURED, afterRemove.status)
        assertFalse(afterRemove.hasEncryptedCredential)
    }

    @Test
    fun unconfiguredCloudAdaptersReturnHonestErrorWithoutFakePostersOrDummyMp4Bytes() = runBlocking {
        val imageReq = ImageGenerationRequest(
            projectId = "proj-test",
            prompt = "Rain-soaked neon street",
            aspectRatio = "16:9",
            resolution = "1080p"
        )
        val videoReq = VideoGenerationRequest(
            projectId = "proj-test",
            prompt = "Drone shot rising over Kashi ghats",
            durationSeconds = 5,
            aspectRatio = "16:9",
            resolution = "1080p"
        )

        val veoErr = GoogleVeoProviderAdapter().generateVideoWithEndpoint(context, videoReq, null, null, BackendProxyHttpTransport.defaultClient())
        val seedanceErr = SeedanceProviderAdapter().generateVideoWithEndpoint(context, videoReq, null, null, BackendProxyHttpTransport.defaultClient())
        val runwayErr = RunwayGen3Adapter().generateVideoWithEndpoint(context, videoReq, null, null, BackendProxyHttpTransport.defaultClient())
        val lumaErr = LumaDreamMachineAdapter().generateVideoWithEndpoint(context, videoReq, null, null, BackendProxyHttpTransport.defaultClient())
        val mjErr = MidjourneyEnterpriseAdapter().generateImageWithEndpoint(context, imageReq, null, null, BackendProxyHttpTransport.defaultClient())

        assertTrue(veoErr is ProviderGenerationResult.Error)
        assertTrue(seedanceErr is ProviderGenerationResult.Error)
        assertTrue(runwayErr is ProviderGenerationResult.Error)
        assertTrue(lumaErr is ProviderGenerationResult.Error)
        assertTrue(mjErr is ProviderGenerationResult.Error)
    }

    @Test
    fun liveHttpProxyProbeTransitionsAllStatusesAndExecutesVideoAsyncPollAndDownload() = runBlocking {
        var authHeaderSeen = ""
        val mp4SampleBytes = byteArrayOf(0x00, 0x00, 0x00, 0x18, 'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(), 1, 2, 3, 4)

        val interceptor = Interceptor { chain ->
            val req = chain.request()
            authHeaderSeen = req.header("Authorization").orEmpty()
            val url = req.url.toString()

            val (code, bodyBytes, contentType) = when {
                url.endsWith("/ok-probe") ->
                    Triple(200, """{"status":"ok","capabilities":["TEXT_TO_VIDEO","4K"]}""".toByteArray(), "application/json")
                url.endsWith("/unauth-probe") ->
                    Triple(401, """{"error":"Invalid bearer token"}""".toByteArray(), "application/json")
                url.endsWith("/down-probe") ->
                    Triple(503, """{"error":"Backend maintenance"}""".toByteArray(), "application/json")
                req.method == "POST" && url.endsWith("/veo/render") ->
                    Triple(200, """{"jobId":"veo-job-771","status":"PROCESSING","estimatedSeconds":4}""".toByteArray(), "application/json")
                req.method == "GET" && url.endsWith("/veo/render/jobs/veo-job-771") ->
                    Triple(200, """{"status":"COMPLETED","videoUrl":"https://cdn.example.internal/assets/final_clip.mp4"}""".toByteArray(), "application/json")
                url == "https://cdn.example.internal/assets/final_clip.mp4" ->
                    Triple(200, mp4SampleBytes, "video/mp4")
                else ->
                    Triple(404, """{"error":"Not found"}""".toByteArray(), "application/json")
            }
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("HTTP $code")
                .body(bodyBytes.toResponseBody(contentType.toMediaType()))
                .build()
        }

        val mockHttp = OkHttpClient.Builder().addInterceptor(interceptor).build()
        BackendProxyHttpTransport.overrideClientForTesting(mockHttp)
        val clientControlCenter = AiProviderControlCenter(context, database.providerConfigDao(), mockHttp)

        // 1. Live probe CONNECTED (200)
        clientControlCenter.saveProviderCredentials("google-veo", "secret-token-live-01", "https://api.example.internal/ok-probe")
        val connectedEntry = clientControlCenter.testProviderConnection("google-veo")
        assertEquals(LiveProviderStatus.CONNECTED, connectedEntry.status)
        assertEquals("Bearer secret-token-live-01", authHeaderSeen)

        // 2. Live probe FAILED (401)
        clientControlCenter.saveProviderCredentials("runway-gen3", "bad-token", "https://api.example.internal/unauth-probe")
        val failedEntry = clientControlCenter.testProviderConnection("runway-gen3")
        assertEquals(LiveProviderStatus.FAILED, failedEntry.status)

        // 3. Live probe UNAVAILABLE (503)
        clientControlCenter.saveProviderCredentials("luma-dream-machine", "tok-503", "https://api.example.internal/down-probe")
        val unavailableEntry = clientControlCenter.testProviderConnection("luma-dream-machine")
        assertEquals(LiveProviderStatus.UNAVAILABLE, unavailableEntry.status)

        // 4. Video adapter full submit -> AsyncQueued -> poll -> binary download
        val adapter = GoogleVeoProviderAdapter(mockHttp)
        val req = VideoGenerationRequest(
            projectId = "proj-veo-e2e",
            prompt = "Rainstorm helicopter shot over cyber fortress",
            durationSeconds = 5,
            aspectRatio = "16:9",
            resolution = "1080p"
        )
        val queued = adapter.generateVideoWithEndpoint(
            context = context,
            request = req,
            customApiKey = "secret-token-live-01",
            endpointUrl = "https://api.example.internal/veo/render",
            httpClient = mockHttp
        )
        assertTrue(queued is ProviderGenerationResult.AsyncQueued)
        val remoteId = (queued as ProviderGenerationResult.AsyncQueued).remoteJobId
        assertEquals("veo-job-771", remoteId)

        val completed = adapter.pollJobStatusWithEndpoint(
            context = context,
            jobId = remoteId,
            customApiKey = "secret-token-live-01",
            endpointUrl = "https://api.example.internal/veo/render",
            httpClient = mockHttp
        )
        assertTrue(completed is ProviderGenerationResult.Success)
        val localUri = (completed as ProviderGenerationResult.Success).assetUri
        val downloaded = File(android.net.Uri.parse(localUri).path!!)
        assertTrue("Downloaded MP4 must exist", downloaded.exists())
        assertEquals(mp4SampleBytes.size.toLong(), downloaded.length())
    }

    @Test
    fun cloudVoiceLipSyncAndMusicHttpsProxiesExecuteWhenConfiguredAndPropagateErrorsHonesty() = runBlocking {
        val sampleWavBase64 = Base64.encodeToString(buildMinimalValidWavBytes(16000, 1600), Base64.NO_WRAP)
        val sampleMp4Bytes = ByteArray(128).also { buf ->
            byteArrayOf(
                0x00, 0x00, 0x00, 0x18,
                'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(),
                'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte()
            ).copyInto(buf)
        }

        val interceptor = Interceptor { chain ->
            val req = chain.request()
            val url = req.url.toString()
            val (code, body, ctype) = when {
                url.endsWith("/voice/tts") ->
                    Triple(200, """{"audioBase64":"$sampleWavBase64","durationSeconds":2}""".toByteArray(), "application/json")
                url.endsWith("/lip/wav2lip") ->
                    Triple(200, """{"videoUrl":"https://cdn.example.internal/lipsync/out.mp4"}""".toByteArray(), "application/json")
                url == "https://cdn.example.internal/lipsync/out.mp4" ->
                    Triple(200, sampleMp4Bytes, "video/mp4")
                url.endsWith("/music/gen") ->
                    Triple(200, """{"audioBase64":"$sampleWavBase64","durationSeconds":4}""".toByteArray(), "application/json")
                url.endsWith("/sfx/fail") ->
                    Triple(500, """{"error":"GPU cluster saturated"}""".toByteArray(), "application/json")
                else -> Triple(200, """{"status":"ok"}""".toByteArray(), "application/json")
            }
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("HTTP $code")
                .body(body.toResponseBody(ctype.toMediaType()))
                .build()
        }
        val mockHttp = OkHttpClient.Builder().addInterceptor(interceptor).build()
        BackendProxyHttpTransport.overrideClientForTesting(mockHttp)
        val liveControl = AiProviderControlCenter(context, database.providerConfigDao(), mockHttp)

        // Save valid HTTPS proxy credentials for Voice, Lip-Sync, Music, and failing SFX
        liveControl.saveProviderCredentials("google-cloud-tts", "key-tts", "https://api.example.internal/voice/tts")
        liveControl.saveProviderCredentials("wav2lip-deploy", "key-lip", "https://api.example.internal/lip/wav2lip")
        liveControl.testProviderConnection("wav2lip-deploy")
        liveControl.saveProviderCredentials("cloud-music-api", "key-mus", "https://api.example.internal/music/gen")
        liveControl.saveProviderCredentials("cloud-sfx-api", "key-sfx", "https://api.example.internal/sfx/fail")

        val registry = GenerationProviderRegistry(database.providerConfigDao(), context)
        val router = IntelligentProviderRouter(context, registry, database.providerConfigDao())
        val charEngine = SupremeCharacterConsistencyEngine(context, database, registry, router)
        val gemini = CinemaGeminiAiService()
        val director = ActingDialogueAndMultilingualDirector(context, database, gemini, router, charEngine)
        val audioService = RealAudioSynthesisAndQcService(context)
        val voiceEngine = VoiceLipSyncAndAudioContinuityEngine(context, database, router, charEngine, director, audioService)

        val dlg = DialogueLineItemEntity(
            lineId = "dlg-cloud-1",
            projectId = "proj-cloud",
            sceneNumber = 1,
            speakingOrder = 1,
            characterId = "char-lead",
            characterName = "Aarav",
            voiceProfileId = "hi-IN-Neural2-A",
            language = "Hindi",
            primaryText = "तूफ़ान रुकने वाला नहीं है।",
            hindiText = "तूफ़ान रुकने वाला नहीं है।",
            englishText = "The storm will not stop.",
            odiaText = "ଝଡ଼ ଅଟକିବ ନାହିଁ।",
            deliveryStyle = "Intense",
            emotionalState = "Determination",
            startTimeMs = 0L,
            endTimeMs = 2000L,
            durationMs = 2000L
        )
        database.dialogueLineItemDao().upsertLine(dlg)

        // 1. Voice cloud proxy
        val voiceRes = voiceEngine.generateVoiceForLine("dlg-cloud-1", "google-cloud-tts", paidApproved = true)
        assertTrue(voiceRes.isSuccess)
        val updatedLine = voiceRes.getOrThrow()
        assertEquals("CLOUD_SYNTHESIZED", updatedLine.audioStatus)
        assertTrue(File(updatedLine.audioFileUri!!).exists())

        // 2. Lip-sync cloud proxy
        val dummyVideo = File(context.cacheDir, "input_clip.mp4").apply { writeBytes(sampleMp4Bytes) }
        val lipJob = voiceEngine.runLipSyncPipeline(
            projectId = "proj-cloud",
            sceneNumber = 1,
            lineId = "dlg-cloud-1",
            characterId = "char-lead",
            inputVideoUri = dummyVideo.absolutePath,
            inputAudioUri = updatedLine.audioFileUri!!,
            providerId = "wav2lip-deploy",
            paidApproved = true
        )
        assertEquals("COMPLETED", lipJob.jobStatus)
        assertNotNull(lipJob.outputVideoUri)
        val lipPath = android.net.Uri.parse(lipJob.outputVideoUri!!).path ?: lipJob.outputVideoUri!!
        assertTrue(File(lipPath).exists())

        // 3. Music cloud proxy
        val dsp = AudioDspAndExportService(context)
        val musicEngine = MusicAndSoundDesignEngine(context, database, gemini, dsp)
        val musicRes = musicEngine.generateMusicComposition(
            MusicGenerationRequest(
                projectId = "proj-cloud",
                sceneNumber = 1,
                title = "Cloud Orchestral Cue",
                promptDescription = "Epic orchestral battle strings in D minor",
                genre = "Epic Action",
                emotionalAtmosphere = "Heroic",
                category = MusicCategoryPreset.ACTION_BGM,
                durationSeconds = 4,
                instruments = "Strings + Brass",
                tempoBpm = 128,
                providerId = "cloud-music-api",
                paidApproved = true
            )
        )
        assertTrue(musicRes.isSuccess)
        assertEquals("CLOUD_AUDIO_GENERATED", musicRes.getOrThrow().providerStatus)

        // 4. HTTP 500 error propagation (SFX)
        val sfxFail = musicEngine.generateSoundEffect(
            projectId = "proj-cloud",
            sceneNumber = 1,
            sfxType = SfxTypePreset.EXPLOSION,
            providerId = "cloud-sfx-api",
            paidApproved = true
        )
        assertTrue(sfxFail.isFailure)
        assertTrue(sfxFail.exceptionOrNull()?.message?.contains("500") == true)
    }

    @Test
    fun apiUsageTrackerEnforcesCostProtectionDuplicateGuardAndGeminiFailsSafeWithoutFirebase() = runBlocking {
        val tracker = ApiUsageTracker.getInstance()
        tracker.updateBudgetConfig(
            BudgetProtectionConfig(
                monthlyBudgetUsd = 0.05,
                dailyRequestLimit = 5,
                requireUserApprovalForPaidCloud = true,
                duplicateWindowMs = 60_000L
            )
        )

        // Unapproved paid call blocked
        val unapproved = tracker.checkBudgetAndDuplicate("google-veo", "VIDEO", "hash-1", 0.02, userApprovedPaidOp = false, isLocalFree = false)
        assertFalse(unapproved.allowed)

        // First approved call allowed
        val ok1 = tracker.checkBudgetAndDuplicate("google-veo", "VIDEO", "hash-1", 0.02, userApprovedPaidOp = true, isLocalFree = false)
        assertTrue(ok1.allowed)

        // Rapid duplicate blocked
        val dup = tracker.checkBudgetAndDuplicate("google-veo", "VIDEO", "hash-1", 0.02, userApprovedPaidOp = true, isLocalFree = false)
        assertFalse(dup.allowed)
        assertTrue(dup.reason?.contains("Duplicate", ignoreCase = true) == true)

        // Exceeding monthly cap blocked
        val overBudget = tracker.checkBudgetAndDuplicate("google-veo", "VIDEO", "hash-2", 0.25, userApprovedPaidOp = true, isLocalFree = false)
        assertFalse(overBudget.allowed)

        // Gemini fails cleanly with descriptive Result.failure without live Firebase backend credentials
        val res = CinemaGeminiAiService().generateSceneBreakdown("Test Film", "Sci-Fi", "Hindi", "Arc text")
        assertTrue(res.isFailure)
    }

    @Test
    fun masterControlEcosystemReflectsUnconfiguredAndLiveConnectedStagesHonesty() = runBlocking {
        FirebaseTestIsolation.initIsolatedDefaultFirebaseApp(
            context = context,
            applicationId = "1:1234567890:android:phase21test",
            projectId = "bikash-ai-studio-test",
            apiKey = "test-init-placeholder-key"
        )
        val registry = GenerationProviderRegistry(database.providerConfigDao(), context)
        val router = IntelligentProviderRouter(context, registry, database.providerConfigDao())
        val jobManager = GenerationJobManager(context, database.generationJobDao(), database.generatedAssetDao(), registry)
        val sec = AccountCreditSecurityAndNotificationManager(
            context, database, com.example.auth.AuthManager(context),
            com.example.billing.SubscriptionCreditManager(context),
            CinemaNotificationManager(context), router
        )
        val assetMgr = GlobalProviderJobAndAssetManager(context, database, registry, router, jobManager, sec)
        val ecosystem = MasterControlEcosystemManager(context, database, EngineController(), registry, router, assetMgr, sec)

        val proj = assetMgr.createIsolatedProject("Phase21 Live Film", "Action", "Hindi", 90, "IMAX").getOrThrow()

        // Default unconfigured: Lip Sync stage blocked, Video engine API_NOT_CONFIGURED
        val enginesBefore = ecosystem.inspectAll20Engines(proj.projectId)
        assertEquals(EcosystemAuditStatus.API_NOT_CONFIGURED, enginesBefore.first { it.engineNumber == 12 }.status)
        assertEquals(EcosystemAuditStatus.API_NOT_CONFIGURED, enginesBefore.first { it.engineNumber == 14 }.status)

        val stagesBefore = ecosystem.evaluateMaster20StepWorkflow(proj.projectId)
        assertEquals(PipelineStageReadiness.BLOCKED, stagesBefore.first { it.stepNumber == 15 }.readiness)

        // Now connect Wav2Lip via real HTTPS probe mock
        val okClient = OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("""{"status":"ok"}""".toByteArray().toResponseBody("application/json".toMediaType()))
                .build()
        }.build()
        val liveControl = AiProviderControlCenter(context, database.providerConfigDao(), okClient)
        liveControl.saveProviderCredentials("wav2lip-deploy", "tok-lip", "https://wav2lip.example.internal/health")
        val probed = liveControl.testProviderConnection("wav2lip-deploy")
        assertEquals(LiveProviderStatus.CONNECTED, probed.status)

        val enginesAfter = ecosystem.inspectAll20Engines(proj.projectId)
        assertEquals(EcosystemAuditStatus.IMPLEMENTED, enginesAfter.first { it.engineNumber == 14 }.status)

        val stagesAfter = ecosystem.evaluateMaster20StepWorkflow(proj.projectId)
        assertTrue(stagesAfter.first { it.stepNumber == 15 }.blockedReasons.isEmpty())
    }

    private fun buildMinimalValidWavBytes(sampleRate: Int, numSamples: Int): ByteArray {
        val dataSize = numSamples * 2
        val buf = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray())
        buf.putInt(36 + dataSize)
        buf.put("WAVE".toByteArray())
        buf.put("fmt ".toByteArray())
        buf.putInt(16)
        buf.putShort(1.toShort())
        buf.putShort(1.toShort())
        buf.putInt(sampleRate)
        buf.putInt(sampleRate * 2)
        buf.putShort(2.toShort())
        buf.putShort(16.toShort())
        buf.put("data".toByteArray())
        buf.putInt(dataSize)
        for (i in 0 until numSamples) {
            buf.putShort((kotlin.math.sin(i * 0.05) * 8000).toInt().toShort())
        }
        return buf.array()
    }
}
