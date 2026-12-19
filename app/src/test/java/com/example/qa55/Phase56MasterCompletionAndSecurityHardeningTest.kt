package com.example.qa55

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ai.providers.BackendProxyHttpTransport
import com.example.data.models.ProviderGenerationResult
import com.example.ui.screens.Phase42SupremeAiCeoScreen
import com.example.ui.screens.Phase51LegalMayaviScreen
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * PHASE 56 — REAL CODEBASE HARDENING, SECURITY FIXES, DEAD-BUTTON REPAIRS,
 * AND 25-MODULE MASTER COMPLETION REGISTER VERIFICATION SUITE.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase56MasterCompletionAndSecurityHardeningTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun p0Security_backendProxyTransportBlocksCleartextHttpSsrfLoopbackMetadataAndPlaceholders() {
        // Must REJECT cleartext HTTP, loopback, cloud metadata, RFC1918 private IPs, and placeholder domains
        assertFalse(BackendProxyHttpTransport.isValidHttpsEndpoint("http://api.runwayml.com/v1/generate"))
        assertFalse(BackendProxyHttpTransport.isValidHttpsEndpoint("https://localhost/v1/generate"))
        assertFalse(BackendProxyHttpTransport.isValidHttpsEndpoint("https://127.0.0.1/v1/generate"))
        assertFalse(BackendProxyHttpTransport.isValidHttpsEndpoint("https://169.254.169.254/latest/meta-data/"))
        assertFalse(BackendProxyHttpTransport.isValidHttpsEndpoint("https://10.0.0.5/internal"))
        assertFalse(BackendProxyHttpTransport.isValidHttpsEndpoint("https://172.16.0.1/internal"))
        assertFalse(BackendProxyHttpTransport.isValidHttpsEndpoint("https://192.168.1.10/internal"))
        assertFalse(BackendProxyHttpTransport.isValidHttpsEndpoint("https://[::1]/local"))
        assertFalse(BackendProxyHttpTransport.isValidHttpsEndpoint("https://api.example.com/v1/video"))
        assertFalse(BackendProxyHttpTransport.isValidHttpsEndpoint("https://your-proxy.run.app/v1"))

        // Must ACCEPT legitimate public HTTPS endpoints
        assertTrue(BackendProxyHttpTransport.isValidHttpsEndpoint("https://cinema-proxy.bikashaistudio.app/v1/generate"))
    }

    @Test
    fun p0Security_backendProxyTransportStripsBearerTokenOnCrossOriginAssetDownloadAndRejectsHttpAsset() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        var capturedCrossOriginAuthHeader: String? = "NOT_CALLED"
        var capturedSameOriginAuthHeader: String? = "NOT_CALLED"

        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                val url = req.url.toString()
                when {
                    url.startsWith("https://proxy.bikashaistudio.app/v1/gen-cross") -> {
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body("""{"status":"COMPLETED","assetUrl":"https://cdn.thirdparty-assets.net/clip.mp4"}""".toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                    url.startsWith("https://cdn.thirdparty-assets.net/clip.mp4") -> {
                        capturedCrossOriginAuthHeader = req.header("Authorization")
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(byteArrayOf(0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70).toResponseBody("video/mp4".toMediaType()))
                            .build()
                    }
                    url.startsWith("https://proxy.bikashaistudio.app/v1/gen-same") -> {
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body("""{"status":"COMPLETED","assetUrl":"https://proxy.bikashaistudio.app/files/clip.mp4"}""".toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                    url.startsWith("https://proxy.bikashaistudio.app/files/clip.mp4") -> {
                        capturedSameOriginAuthHeader = req.header("Authorization")
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(byteArrayOf(0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70).toResponseBody("video/mp4".toMediaType()))
                            .build()
                    }
                    else -> {
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body("""{"status":"COMPLETED","assetUrl":"http://insecure.cdn.net/clip.mp4"}""".toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                }
            }
            .build()

        // 1. Cross-origin HTTPS download must STRIP Authorization Bearer header
        val crossRes = BackendProxyHttpTransport.submitMediaGeneration(
            context = app,
            providerName = "TestProxy",
            endpointUrl = "https://proxy.bikashaistudio.app/v1/gen-cross",
            bearerToken = "super-secret-token",
            payload = org.json.JSONObject().put("prompt", "test"),
            outputSubdir = "test_hardening",
            filePrefix = "cross",
            fileExtension = "mp4",
            client = mockClient
        )
        assertTrue(crossRes is ProviderGenerationResult.Success)
        assertNull("Bearer token MUST NOT leak to cross-origin CDN host", capturedCrossOriginAuthHeader)

        // 2. Same-origin HTTPS download preserves Authorization Bearer header
        val sameRes = BackendProxyHttpTransport.submitMediaGeneration(
            context = app,
            providerName = "TestProxy",
            endpointUrl = "https://proxy.bikashaistudio.app/v1/gen-same",
            bearerToken = "super-secret-token",
            payload = org.json.JSONObject().put("prompt", "test"),
            outputSubdir = "test_hardening",
            filePrefix = "same",
            fileExtension = "mp4",
            client = mockClient
        )
        assertTrue(sameRes is ProviderGenerationResult.Success)
        assertEquals("Bearer super-secret-token", capturedSameOriginAuthHeader)

        // 3. Cleartext http:// asset URL returned by proxy MUST BE REJECTED
        val httpRes = BackendProxyHttpTransport.submitMediaGeneration(
            context = app,
            providerName = "TestProxy",
            endpointUrl = "https://proxy.bikashaistudio.app/v1/gen-http",
            bearerToken = "super-secret-token",
            payload = org.json.JSONObject().put("prompt", "test"),
            outputSubdir = "test_hardening",
            filePrefix = "http_bad",
            fileExtension = "mp4",
            client = mockClient
        )
        assertTrue("Cleartext http:// asset download must fail cleanly", httpRes is ProviderGenerationResult.Error)
    }

    @Test
    fun masterCompletionRegister_auditsAll25Modules14DevAgentsAndAllAiProvidersTruthfully() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = Phase55HistoryAndSchedulerStore(app)
        val summary = Phase56MasterCompletionRegister.buildLiveMasterAudit(
            context = app,
            persistedState = store.loadState()
        )

        assertEquals("Must audit all 25 core BIKASH AI STUDIO modules", 25, summary.totalModules)
        assertEquals("Must coordinate all 14 autonomous dev specialists", 14, summary.devSpecialists.size)
        assertTrue("Must audit >= 6 AI model providers", summary.providerAudit.size >= 6)
        assertEquals("Zero critical failures expected after P0/P1 repairs", 0, summary.failedCount)
        assertEquals("Must NEVER fabricate LIVE VERIFIED on headless JVM", 0, summary.liveVerifiedCount)
        assertTrue("External paid/unconfigured providers must be honestly marked OWNER_SETUP_REQUIRED", summary.ownerSetupRequiredCount >= 1)
        assertTrue("Headless MediaCodec export must be honestly marked BLOCKED", summary.blockedCount >= 1)
        assertEquals(0.0, summary.actualSpentInr, 0.0001)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun p1DeadUiRepair_phase51AiDisclosedChipNavigatesToSafetyTab() {
        composeRule.setContent {
            MaterialTheme {
                Phase51LegalMayaviScreen(onBack = {})
            }
        }
        composeRule.onNodeWithTag("phase51_ai_disclosed_chip").assertIsDisplayed().performClick()
        // Tapping the previously dead AssistChip now navigates directly to Tab 5 (Safety & Owner)
        composeRule.onNodeWithTag("phase51_tab_5").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun p1Integration_supremeAiCeoLaunchesMayaviQaAndMasterCompletionDirectly() {
        var navigatedRoute: String? = null
        composeRule.setContent {
            MaterialTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = { navigatedRoute = it }
                )
            }
        }
        composeRule.onNodeWithTag("ceo42_open_mayavi_qa_button").assertIsDisplayed().performClick()
        assertEquals("MAYAVI_QA_CEO", navigatedRoute)
    }
}
