package com.example.audio24

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import com.example.ui.screens.Phase24AudioStudioContent
import com.example.ui.theme.DarkCinematicTheme
import com.example.video23.ClientAuthTokenProvider
import com.example.video23.SecureBackendConfiguration
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Phase 24 Jetpack Compose UI tests verifying:
 * - Hindi, English, and Odia selection, archetypes, emotions, voice profile & dialogue persistence
 * - Lip-Sync honest preview-only / API NOT CONFIGURED display & Timeline WAV export disablement
 * - Workflow & API tab security rejection for HTTP URLs & Paid Cost Approval dialog (MOCKED backend)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class Phase24AudioStudioScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private var activeViewModel: Phase24AudioViewModel? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        activeViewModel?.stopObservers()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    private fun waitUntilWithMainLooper(timeoutMillis: Long = 5_000L, condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
    }

    private fun createViewModel(
        gateway: SecureAudioBackendGateway = HttpsSecureAudioBackendGateway(context)
    ): Phase24AudioViewModel {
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
        val coordinator = Phase24AudioProductionCoordinator(context, database, manager)
        return Phase24AudioViewModel(coordinator, database, "proj-ui-24").also {
            activeViewModel = it
        }
    }

    @Test
    fun voiceStudioSupportsHindiEnglishOdiaAndProfileDialoguePersistence() {
        val vm = createViewModel()
        composeRule.setContent {
            DarkCinematicTheme {
                Phase24AudioStudioContent(
                    viewModel = vm,
                    onNavigateBack = {},
                    onOpenVideoEngine = {},
                    onOpenFilmEditor = {},
                    enableNativePlayerInTests = false
                )
            }
        }

        // Verify all 3 languages selectable
        composeRule.onNodeWithTag("phase24_lang_english").performClick()
        assertEquals(AudioLanguage.ENGLISH, vm.uiState.value.selectedLanguage)

        composeRule.onNodeWithTag("phase24_lang_odia").performClick()
        assertEquals(AudioLanguage.ODIA, vm.uiState.value.selectedLanguage)

        composeRule.onNodeWithTag("phase24_lang_hindi").performClick()
        assertEquals(AudioLanguage.HINDI, vm.uiState.value.selectedLanguage)

        // Select Hero archetype + Powerful emotion & save voice profile
        composeRule.onNodeWithTag("phase24_archetype_hero").performClick()
        composeRule.onNodeWithTag("phase24_emotion_powerful").performClick()
        composeRule.onNodeWithTag("phase24_character_name_input").performScrollTo().performTextInput("Vikram")
        composeRule.onNodeWithTag("phase24_save_voice_profile_button").performScrollTo().performClick()

        waitUntilWithMainLooper(5_000L) { vm.uiState.value.voiceProfiles.any { it.characterName == "Vikram" } }
        assertEquals(1, vm.uiState.value.voiceProfiles.size)

        // Map a Hindi dialogue line via ViewModel-backed editor
        vm.updateDialogueTextDraft("यह युद्ध सच्चाई के लिए है।")
        vm.saveDialogueLine()
        waitUntilWithMainLooper(5_000L) { vm.uiState.value.dialogueMappings.isNotEmpty() }
        assertEquals("Vikram", vm.uiState.value.dialogueMappings.first().characterName)
        assertEquals("HINDI", vm.uiState.value.dialogueMappings.first().language)
    }

    @Test
    fun lipSyncAndTimelineTabsRemainHonestWithoutBackendOrAudio() {
        val vm = createViewModel()
        composeRule.setContent {
            DarkCinematicTheme {
                Phase24AudioStudioContent(
                    viewModel = vm,
                    onNavigateBack = {},
                    onOpenVideoEngine = {},
                    onOpenFilmEditor = {},
                    enableNativePlayerInTests = false
                )
            }
        }

        // Switch to Lip-Sync tab
        composeRule.onNodeWithTag("phase24_tab_lipsync").performClick()
        waitUntilWithMainLooper(5_000L) { vm.uiState.value.selectedTabIndex == 3 }
        composeRule.onNodeWithTag("phase24_lipsync_provider_status_card").assertIsDisplayed()
        composeRule.onNodeWithTag("phase24_create_lipsync_session_button").performScrollTo().performClick()

        waitUntilWithMainLooper(5_000L) { vm.uiState.value.lipSyncSessions.isNotEmpty() }
        val session = vm.uiState.value.lipSyncSessions.first()
        assertEquals(LipSyncStatus.AWAITING_PROVIDER_CONFIG.name, session.status)

        // Switch to Multi-Track Timeline tab and verify WAV export is disabled with zero real WAV files
        composeRule.onNodeWithTag("phase24_tab_timeline").performClick()
        waitUntilWithMainLooper(5_000L) { vm.uiState.value.selectedTabIndex == 4 }
        composeRule.onNodeWithTag("phase24_export_timeline_wav_button").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun workflowAndApiTabRejectsHttpUrlAndGatesPaidJobWithApprovalDialog() {
        val mockedGateway = HttpsSecureAudioBackendGateway(
            context = context,
            initialConfig = SecureBackendConfiguration(),
            tokenProvider = object : ClientAuthTokenProvider {
                override fun isUserSignedIn(): Boolean = true
                override suspend fun fetchFirebaseIdToken(): String = "mock-id-token"
                override suspend fun fetchAppCheckToken(): String = "mock-appcheck-token"
            },
            httpClient = OkHttpClient.Builder()
                .addInterceptor(Interceptor { chain ->
                    val req = chain.request()
                    val body = when {
                        req.url.encodedPath.endsWith("/status") ->
                            """{"status":"READY","message":"MOCKED backend ready"}"""
                        else ->
                            """{"jobId":"mock-mus-1","status":"QUEUED","message":"MOCKED queued"}"""
                    }
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(body.toResponseBody("application/json".toMediaType()))
                        .build()
                })
                .build()
        )
        val vm = createViewModel(mockedGateway)

        composeRule.setContent {
            DarkCinematicTheme {
                Phase24AudioStudioContent(
                    viewModel = vm,
                    onNavigateBack = {},
                    onOpenVideoEngine = {},
                    onOpenFilmEditor = {},
                    enableNativePlayerInTests = false
                )
            }
        }

        // Open Workflow & API tab
        composeRule.onNodeWithTag("phase24_tab_workflow").performClick()
        waitUntilWithMainLooper(5_000L) { vm.uiState.value.providerStatuses.isNotEmpty() }
        assertTrue(
            vm.uiState.value.providerStatuses.any {
                it.providerId == OpenAiTtsProxyAdapter.PROVIDER_ID && it.status == AudioProviderStatus.API_NOT_CONFIGURED
            }
        )

        // Attempt unsafe HTTP backend URL -> must be rejected
        vm.updateBackendUrlDraft("http://unsafe.example.com")
        vm.saveBackendConfig()
        waitUntilWithMainLooper(5_000L) { vm.uiState.value.bannerMessage?.contains("Rejected", ignoreCase = true) == true }

        // Save valid HTTPS backend URL (MOCKED transport) and request a paid music job -> Paid Approval Dialog must appear
        vm.updateBackendUrlDraft("https://audio-proxy.bikashcinema.app")
        vm.saveBackendConfig()
        waitUntilWithMainLooper(5_000L) {
            vm.uiState.value.providerStatuses.any {
                it.providerId == AuthorizedMusicProxyAdapter.PROVIDER_ID && it.status == AudioProviderStatus.READY
            }
        }

        vm.saveMusicPlan()
        waitUntilWithMainLooper(5_000L) { vm.uiState.value.musicPlans.isNotEmpty() }
        val planId = vm.uiState.value.musicPlans.first().planId

        vm.requestPaidCloudJob(
            jobType = Phase24AudioJobType.MUSIC_GENERATION,
            providerId = AuthorizedMusicProxyAdapter.PROVIDER_ID,
            targetEntityId = planId
        )
        waitUntilWithMainLooper(5_000L) { vm.uiState.value.pendingPaidJobRequest != null }
        composeRule.onNodeWithTag("phase24_confirm_paid_job_button").assertIsDisplayed()
        composeRule.onNodeWithTag("phase24_cancel_paid_job_button").performClick()
        waitUntilWithMainLooper(5_000L) { vm.uiState.value.pendingPaidJobRequest == null }
    }
}
