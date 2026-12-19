package com.example.zerocost52

import android.app.Application
import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import com.example.ui.screens.Phase52ZeroCostGeniusScreen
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
class Phase52ZeroCostGeniusScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var db: CinemaAppDatabase
    private lateinit var vmStore: ViewModelStore
    private lateinit var viewModel: Phase52ZeroCostGeniusViewModel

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
                    return Phase52ZeroCostGeniusViewModel(app, Phase52ZeroCostGeniusEngine(db, null)) as T
                }
            }
        )[Phase52ZeroCostGeniusViewModel::class.java]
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
    fun testPhoneLayoutOneClickZeroCostModeProblemSolverAndFreeTech() {
        composeRule.setContent {
            DarkCinematicTheme {
                Phase52ZeroCostGeniusScreen(onBack = {}, viewModel = viewModel)
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase52_phone_tabs").assertExists()
        composeRule.onNodeWithTag("phase52_one_click_zerocost_btn").assertExists().performClick()
        composeRule.waitForIdle()

        // Tab 1: Problem Solver & Paid Alternative Intelligence
        composeRule.onNodeWithTag("phase52_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase52_alt_query_gpu_btn").assertExists().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("phase52_alt_intel_box").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase52_alt_intel_box").assertExists()

        // Tab 2: Free Tech & 10 BIKASH Free Engines
        composeRule.onNodeWithTag("phase52_tab_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase52_freetech_engines_list").assertExists()
    }

    @Test
    @Config(qualifiers = "w1024dp-h720dp-land")
    fun testTabletLayoutNavigationRailInfraAutoPauseAndFinancialProtectionGuard() {
        composeRule.setContent {
            DarkCinematicTheme {
                Phase52ZeroCostGeniusScreen(onBack = {}, viewModel = viewModel)
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase52_tablet_nav_rail").assertExists()

        // Tab 4: 6-Level Infra & Self-Dev
        composeRule.onNodeWithTag("phase52_tab_4").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase52_infra_selfdev_list").assertExists()

        // Tab 5: Safety & Owner Controls
        composeRule.onNodeWithTag("phase52_tab_5").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase52_emergency_shutdown_switch").assertExists()
        composeRule.onNodeWithTag("phase52_financial_guard_btn").assertExists().performClick()
        composeRule.waitForIdle()
    }
}
