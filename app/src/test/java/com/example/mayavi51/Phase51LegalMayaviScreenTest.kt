package com.example.mayavi51

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import com.example.ui.screens.Phase51LegalMayaviScreen
import com.example.ui.theme.DarkCinematicTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase51LegalMayaviScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var db: CinemaAppDatabase
    private lateinit var vmStore: ViewModelStore
    private lateinit var viewModel: Phase51LegalMayaviViewModel

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        vmStore = ViewModelStore()
        viewModel = ViewModelProvider(
            vmStore,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return Phase51LegalMayaviViewModel(app, Phase51LegalMayaviEngine(db, null)) as T
                }
            }
        )[Phase51LegalMayaviViewModel::class.java]
    }

    @After
    fun tearDown() {
        vmStore.clear()
        Thread.sleep(150)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        db.close()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port")
    fun testPhoneLayoutTabsOneClickMayaviLegalQueryAndFullBodyCamera() {
        composeRule.setContent {
            DarkCinematicTheme {
                Phase51LegalMayaviScreen(
                    onBack = {},
                    viewModel = viewModel
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase51_phone_tabs").assertExists()
        composeRule.onNodeWithTag("phase51_one_click_mayavi_btn").assertExists().performClick()
        composeRule.waitForIdle()

        // Legal & Play tab
        composeRule.onNodeWithTag("phase51_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase51_legal_query_copyright_btn").assertExists().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("phase51_legal_answer_box").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase51_legal_answer_box").assertExists()

        // Character & Full-Body Camera tab
        composeRule.onNodeWithTag("phase51_tab_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase51_fullbody_capture_btn").assertExists().performClick()
        composeRule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w1024dp-h720dp-land")
    fun testTabletLayoutNavigationRailGooglePartnershipAndSafetyControls() {
        composeRule.setContent {
            DarkCinematicTheme {
                Phase51LegalMayaviScreen(
                    onBack = {},
                    viewModel = viewModel
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase51_tablet_nav_rail").assertExists()

        // Google & AI Models tab
        composeRule.onNodeWithTag("phase51_tab_4").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase51_google_models_tab_list").assertExists()

        // Safety & Owner tab
        composeRule.onNodeWithTag("phase51_tab_5").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase51_emergency_shutdown_switch").assertExists()
        composeRule.onNodeWithTag("phase51_safety_guard_btn").assertExists().performClick()
        composeRule.waitForIdle()
    }
}
