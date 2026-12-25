package com.example.ai.providers

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.models.GenerationMediaType
import com.example.data.models.GenerationMode
import com.example.data.models.ProviderConnectionStatus
import com.example.data.models.ProviderGenerationResult
import com.example.data.models.VideoGenerationRequest
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LtxZeroGpuVideoAdapterTest {

    @Test
    fun testRegisteredInProviderRegistryAsConnectedFreeVideoProvider() = runBlocking {
        val registry = GenerationProviderRegistry()
        val provider = registry.getVideoProviders().find { it.id == LtxZeroGpuVideoAdapter.PROVIDER_ID }
        assertNotNull("LTX-Video ZeroGPU must be registered", provider)
        assertEquals(GenerationMediaType.VIDEO, provider?.category)
        assertEquals(ProviderConnectionStatus.CONNECTED, provider?.status)
        assertTrue(provider?.isApiKeyConfigured == true)
        assertTrue(provider?.supportedModes?.contains(GenerationMode.TEXT_TO_VIDEO) == true)

        val dynamic = registry.getDynamicProviders().find { it.id == LtxZeroGpuVideoAdapter.PROVIDER_ID }
        assertEquals(ProviderConnectionStatus.CONNECTED, dynamic?.status)
        assertTrue(dynamic?.isApiKeyConfigured == true)
    }

    @Test
    fun testPayloadMatchesGradioSchemaAndDimensions() {
        assertEquals(704 to 512, LtxZeroGpuVideoAdapter.resolveDimensions("16:9"))
        assertEquals(512 to 704, LtxZeroGpuVideoAdapter.resolveDimensions("9:16"))
        assertEquals(512 to 512, LtxZeroGpuVideoAdapter.resolveDimensions("1:1"))

        val payload = LtxZeroGpuVideoAdapter.buildTextToVideoPayload(
            prompt = "Golden Himalayan dawn over misty valley",
            width = 704,
            height = 512,
            durationSeconds = 99, // must clamp to 5
            seed = 12345,
            randomizeSeed = false
        )
        val data = payload.getJSONArray("data")
        assertEquals(13, data.length())
        assertEquals("Golden Himalayan dawn over misty valley", data.getString(0))
        assertEquals(512, data.getInt(4))
        assertEquals(704, data.getInt(5))
        assertEquals("text-to-video", data.getString(6))
        assertEquals(5, data.getInt(7))
        assertEquals(12345, data.getInt(9))
        assertEquals(false, data.getBoolean(10))
    }

    @Test
    fun testSseParserExtractsCompleteAndErrorAndIncomplete() {
        val completeSse = """
            event: heartbeat
            data: null

            event: complete
            data: [{"video":{"path":"/tmp/gradio/abc/output.mp4","url":"https://lightricks-ltx-video-distilled.hf.space/gradio_api/file=/tmp/gradio/abc/output.mp4"},"subtitles":null}, 42]
        """.trimIndent()
        val ok = LtxZeroGpuVideoAdapter.parseGradioSseOutput(completeSse, LtxZeroGpuVideoAdapter.DEFAULT_BASE_URL)
        assertTrue(ok is GradioSseParseResult.Complete)
        assertEquals(
            "https://lightricks-ltx-video-distilled.hf.space/gradio_api/file=/tmp/gradio/abc/output.mp4",
            (ok as GradioSseParseResult.Complete).videoUrl
        )

        val errSse = "event: error\ndata: ZeroGPU quota exceeded"
        val err = LtxZeroGpuVideoAdapter.parseGradioSseOutput(errSse, LtxZeroGpuVideoAdapter.DEFAULT_BASE_URL)
        assertTrue(err is GradioSseParseResult.Error)
        assertTrue((err as GradioSseParseResult.Error).message.contains("quota"))

        val incompleteSse = "event: heartbeat\ndata: null"
        val inc = LtxZeroGpuVideoAdapter.parseGradioSseOutput(incompleteSse, LtxZeroGpuVideoAdapter.DEFAULT_BASE_URL)
        assertTrue(inc is GradioSseParseResult.Incomplete)
    }

    @Test
    fun testHostAllowlistBlocksUntrustedAndLocalUrls() {
        assertTrue(LtxZeroGpuVideoAdapter.isAllowedHfEndpoint("https://lightricks-ltx-video-distilled.hf.space"))
        assertTrue(LtxZeroGpuVideoAdapter.isAllowedHfEndpoint("https://deeprat-ltx-video-zerogpu-optimized.hf.space/gradio_api"))
        assertFalse(LtxZeroGpuVideoAdapter.isAllowedHfEndpoint("https://evil.example.com/video.mp4"))
        assertFalse(LtxZeroGpuVideoAdapter.isAllowedHfEndpoint("http://127.0.0.1:8080/video.mp4"))
        assertFalse(LtxZeroGpuVideoAdapter.isAllowedHfEndpoint("https://169.254.169.254/latest/meta-data"))
    }

    @Test
    fun testRejectsBlankPromptWithoutNetworkCall() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        var called = false
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                called = true
                chain.proceed(chain.request())
            }
            .build()
        val adapter = LtxZeroGpuVideoAdapter(client = client)
        val result = adapter.generateRealAiVideo(context, prompt = "   ")
        assertTrue(result.isFailure)
        assertFalse("Blank prompt must never trigger HTTP", called)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun testFullStreamingFlowValidatesMp4HeaderAndSha256() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val fakeMp4 = ByteArray(2048).apply {
            this[4] = 'f'.code.toByte()
            this[5] = 't'.code.toByte()
            this[6] = 'y'.code.toByte()
            this[7] = 'p'.code.toByte()
            this[8] = 'i'.code.toByte()
            this[9] = 's'.code.toByte()
            this[10] = 'o'.code.toByte()
            this[11] = 'm'.code.toByte()
        }
        val interceptor = Interceptor { chain ->
            val url = chain.request().url.toString()
            when {
                url.endsWith("/gradio_api/call/text_to_video") -> Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("""{"event_id":"evt_test_123456"}""".toResponseBody("application/json".toMediaType()))
                    .build()
                url.endsWith("/gradio_api/call/text_to_video/evt_test_123456") -> Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(
                        ("event: complete\n" +
                            "data: [{\"video\":{\"url\":\"https://lightricks-ltx-video-distilled.hf.space/gradio_api/file=/tmp/out.mp4\"}}, 99]\n\n")
                            .toResponseBody("text/event-stream".toMediaType())
                    )
                    .build()
                url.contains("/gradio_api/file=/tmp/out.mp4") -> Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(fakeMp4.toResponseBody("video/mp4".toMediaType()))
                    .build()
                else -> Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(404)
                    .message("Not Found")
                    .body("".toResponseBody("text/plain".toMediaType()))
                    .build()
            }
        }
        val adapter = LtxZeroGpuVideoAdapter(
            client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        )
        val gen = adapter.generateVideo(
            context = context,
            request = VideoGenerationRequest(
                projectId = "proj_test",
                prompt = "Sunrise over valley",
                durationSeconds = 2,
                aspectRatio = "16:9",
                resolution = "704x512"
            )
        )
        assertTrue("Expected Success but got $gen", gen is ProviderGenerationResult.Success)
        val success = gen as ProviderGenerationResult.Success
        assertTrue(success.details?.contains("silent AI clip") == true)
        val file = File(android.net.Uri.parse(success.assetUri).path!!)
        assertTrue(file.exists() && file.length() == 2048L)
        assertTrue(file.delete())
    }

    @Test
    fun testRejectsCorruptNonMp4DownloadHonesty() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val interceptor = Interceptor { chain ->
            val url = chain.request().url.toString()
            when {
                url.endsWith("/gradio_api/call/text_to_video") -> Response.Builder()
                    .request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                    .body("""{"event_id":"evt_bad_123456"}""".toResponseBody("application/json".toMediaType())).build()
                url.endsWith("/gradio_api/call/text_to_video/evt_bad_123456") -> Response.Builder()
                    .request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                    .body("event: complete\ndata: [{\"video\":{\"url\":\"https://lightricks-ltx-video-distilled.hf.space/gradio_api/file=/tmp/bad.mp4\"}}]\n"
                        .toResponseBody("text/event-stream".toMediaType())).build()
                else -> Response.Builder()
                    .request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                    .body("<html>not an mp4</html>".toResponseBody("text/html".toMediaType())).build()
            }
        }
        val adapter = LtxZeroGpuVideoAdapter(
            client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        )
        val res = adapter.generateRealAiVideo(context, prompt = "test corrupt response")
        assertTrue("Corrupt HTML must be rejected as invalid MP4", res.isFailure)
        assertTrue(res.exceptionOrNull()?.message?.contains("MP4 header") == true)
    }
}
