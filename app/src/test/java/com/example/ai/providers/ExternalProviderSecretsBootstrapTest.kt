package com.example.ai.providers

import android.content.Context
import android.util.Base64
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import com.example.data.models.ProviderConnectionStatus
import com.example.diagnostic.EngineAuditStatus
import com.example.diagnostic.EngineDiagnosticManager
import com.example.engines.AudioCinemaEngineAdapter
import com.example.engines.CinematicEngineType
import com.example.engines.EngineProviderStatus
import com.example.engines.MotionVisualCinemaEngineAdapter
import com.example.media.export17.ExportResolution
import com.example.media.export17.ExternalVideoGenerationRequest
import com.example.media.export17.ExternalVideoGenerationResult
import com.example.media.export17.ExternalVideoProviderStatus
import com.example.media.export17.RegistryBackedExternalVideoProvider
import com.example.security.EncryptedSecretManager
import kotlinx.coroutines.runBlocking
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExternalProviderSecretsBootstrapTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var secretManager: EncryptedSecretManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        secretManager = EncryptedSecretManager.getInstance(context)
        secretManager.clearAllSecrets()
        ExternalProviderSecretsBootstrap.resetForTesting()
    }

    @After
    fun tearDown() {
        secretManager.clearAllSecrets()
        ExternalProviderSecretsBootstrap.resetForTesting()
        database.close()
    }

    @Test
    fun zeroSecretsBakedInApkAndPlaceholdersOrNonHttpsAreStrictlyRejected() = runBlocking {
        // Security requirement: ZERO third-party provider secrets are read from APK BuildConfig
        val buildConfigSpecs = ExternalProviderSecretsBootstrap.buildConfigProviderSpecs()
        assertTrue("APK BuildConfig must not embed third-party secrets", buildConfigSpecs.isEmpty())

        val report = ExternalProviderSecretsBootstrap.syncBuildConfigSecrets(
            context = context,
            providerConfigDao = database.providerConfigDao(),
            force = true
        )
        assertTrue(report.syncedProviderIds.isEmpty())

        // Placeholder values and insecure HTTP endpoints must be strictly rejected on opt-in
        val rejectedReport = ExternalProviderSecretsBootstrap.syncSpecs(
            context = context,
            providerConfigDao = database.providerConfigDao(),
            specs = listOf(
                BuildConfigProviderSpec(
                    providerId = "google-veo",
                    displayName = "Insecure Proxy",
                    rawApiKey = "sk-live-test-token-123456",
                    endpointUrl = "http://insecure.proxy.internal/generate"
                ),
                BuildConfigProviderSpec(
                    providerId = "seedance-video",
                    displayName = "Placeholder Key",
                    rawApiKey = "YOUR_SEEDANCE_API_KEY",
                    endpointUrl = "https://your-seedance-proxy.example.com/v1/generate"
                )
            )
        )
        assertTrue(rejectedReport.syncedProviderIds.isEmpty())
        assertEquals(listOf("google-veo", "seedance-video"), rejectedReport.skippedPlaceholderIds)
    }

    @Test
    fun realNonPlaceholderSecretsUnlockEnginesDiagnosticsAndEncryptRoomStorage() = runBlocking {
        val dao = database.providerConfigDao()
        val specs = listOf(
            BuildConfigProviderSpec(
                providerId = "google-veo",
                displayName = "Google Veo",
                rawApiKey = "sk-veo-live-secret-998877",
                endpointUrl = "https://studio-proxy.bikash.dev/v1/veo"
            ),
            BuildConfigProviderSpec(
                providerId = "wav2lip-deploy",
                displayName = "Wav2Lip",
                rawApiKey = "sk-lipsync-live-secret-112233",
                endpointUrl = "https://studio-proxy.bikash.dev/v1/lipsync"
            ),
            BuildConfigProviderSpec(
                providerId = "elevenlabs-tts",
                displayName = "ElevenLabs",
                rawApiKey = "sk-voice-live-secret-445566",
                endpointUrl = "https://studio-proxy.bikash.dev/v1/voice"
            ),
            BuildConfigProviderSpec(
                providerId = "cloud-music-api",
                displayName = "Cloud Music",
                rawApiKey = "sk-music-live-secret-778899",
                endpointUrl = "https://studio-proxy.bikash.dev/v1/music"
            ),
            BuildConfigProviderSpec(
                providerId = "cloud-sfx-api",
                displayName = "Cloud SFX",
                rawApiKey = "sk-sfx-live-secret-334455",
                endpointUrl = "https://studio-proxy.bikash.dev/v1/sfx"
            )
        )

        val report = ExternalProviderSecretsBootstrap.syncSpecs(context, dao, specs)
        assertEquals(5, report.syncedProviderIds.size)

        // Verify zero plaintext secret persisted in Room SQLite
        val veoRow = dao.getConfig("google-veo")
        assertNotNull(veoRow)
        assertTrue(EncryptedSecretManager.isReferenceToken(veoRow?.apiKey))
        assertFalse(veoRow?.apiKey.orEmpty().contains("sk-veo-live-secret"))

        // Verify Engines #9, #10, #11, #12, #13 now probe as READY
        val videoAdapter = MotionVisualCinemaEngineAdapter(CinematicEngineType.VIDEO_DIFFUSION, context, secretManager)
        assertEquals(EngineProviderStatus.READY, videoAdapter.probeProviderReadiness().first)

        val voiceAdapter = AudioCinemaEngineAdapter(CinematicEngineType.VOICE_SYNTHESIS, context, secretManager)
        assertEquals(EngineProviderStatus.READY, voiceAdapter.probeProviderReadiness().first)

        val lipSyncAdapter = AudioCinemaEngineAdapter(CinematicEngineType.LIP_SYNC, context, secretManager)
        assertEquals(EngineProviderStatus.READY, lipSyncAdapter.probeProviderReadiness().first)

        val musicAdapter = AudioCinemaEngineAdapter(CinematicEngineType.MUSIC_SCORE, context, secretManager)
        assertEquals(EngineProviderStatus.READY, musicAdapter.probeProviderReadiness().first)

        val sfxAdapter = AudioCinemaEngineAdapter(CinematicEngineType.SOUND_EFFECTS, context, secretManager)
        assertEquals(EngineProviderStatus.READY, sfxAdapter.probeProviderReadiness().first)

        // Verify Registry + EngineDiagnosticManager report CONNECTED / COMPLETE
        val registry = GenerationProviderRegistry(dao, context)
        val veoProvider = registry.getDynamicProviders().first { it.id == "google-veo" }
        assertEquals(ProviderConnectionStatus.CONNECTED, veoProvider.status)

        val diagnostic = EngineDiagnosticManager(context, database, registry).runFullDiagnostic()
        val itemMap = diagnostic.engineItems.associateBy { it.engineNumber }
        assertEquals(EngineAuditStatus.COMPLETE, itemMap.getValue(12).implementationStatus)
        assertEquals(EngineAuditStatus.COMPLETE, itemMap.getValue(13).implementationStatus)
        assertEquals(EngineAuditStatus.COMPLETE, itemMap.getValue(14).implementationStatus)
        assertEquals(EngineAuditStatus.COMPLETE, itemMap.getValue(15).implementationStatus)
        assertEquals(EngineAuditStatus.COMPLETE, itemMap.getValue(16).implementationStatus)
    }

    @Test
    fun registryBackedExternalVideoProviderDispatchesRealHttpsRequestWhenConfigured() = runBlocking {
        val dao = database.providerConfigDao()
        ExternalProviderSecretsBootstrap.syncSpecs(
            context = context,
            providerConfigDao = dao,
            specs = listOf(
                BuildConfigProviderSpec(
                    providerId = "google-veo",
                    displayName = "Google Veo",
                    rawApiKey = "sk-live-veo-bearer-token",
                    endpointUrl = "https://video-proxy.bikash.dev/v1/generate"
                )
            )
        )

        var capturedAuthHeader: String? = null
        var capturedUrl: String? = null
        val minimalMp4Payload = byteArrayOf(
            0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70, // ftyp box header
            0x6D, 0x70, 0x34, 0x32, 0x00, 0x00, 0x00, 0x00
        )
        val mockHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                capturedAuthHeader = req.header("Authorization")
                capturedUrl = req.url.toString()
                val json = JSONObject().apply {
                    put("status", "COMPLETED")
                    put("durationSeconds", 10)
                    put("videoBase64", Base64.encodeToString(minimalMp4Payload, Base64.NO_WRAP))
                }
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(json.toString().toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val registry = GenerationProviderRegistry(dao, context)
        val externalProvider = RegistryBackedExternalVideoProvider(
            providerRegistry = registry,
            context = context,
            httpClient = mockHttpClient
        )

        val available = externalProvider.inspectAvailableProviders()
        val veoDescriptor = available.first { it.providerId == "google-veo" }
        assertEquals(ExternalVideoProviderStatus.READY, veoDescriptor.status)

        val result = externalProvider.requestCloudVideoGeneration(
            ExternalVideoGenerationRequest(
                jobId = "job-veo-live-01",
                providerId = "google-veo",
                projectTitle = "Mayaavi",
                promptSummary = "Opening temple reveal in monsoon rain",
                resolution = ExportResolution.FHD_1080P,
                fps = 24,
                sceneCount = 2
            )
        )

        assertEquals("Bearer sk-live-veo-bearer-token", capturedAuthHeader)
        assertEquals("https://video-proxy.bikash.dev/v1/generate", capturedUrl)
        assertTrue("Expected Completed result, got $result", result is ExternalVideoGenerationResult.Completed)
        val completed = result as ExternalVideoGenerationResult.Completed
        assertEquals("google-veo", completed.providerId)
        assertEquals(10_000L, completed.durationMs)
        assertNotNull(completed.localMp4Path)
        assertTrue(File(completed.localMp4Path!!).exists())
    }
}
