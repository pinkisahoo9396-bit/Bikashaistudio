package com.example.infra50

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
import com.example.ui.screens.Phase50GlobalInfraScreen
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
class Phase50GlobalInfraScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var db: CinemaAppDatabase
    private lateinit var engine: Phase50GlobalInfraEngine
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var viewModel: Phase50GlobalInfraViewModel

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = Phase50GlobalInfraEngine(db, null)
        viewModelStore = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return Phase50GlobalInfraViewModel(app, engine) as T
            }
        }
        viewModel = ViewModelProvider(viewModelStore, factory)[Phase50GlobalInfraViewModel::class.java]
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        Thread.sleep(150)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        db.close()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port")
    fun phoneLayoutRendersTabsAndExecutes14StepCommandAndOwnerShutdown() {
        composeRule.setContent {
            DarkCinematicTheme {
                Phase50GlobalInfraScreen(
                    onBack = {},
                    onNavigateModule = {},
                    viewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("phase50_phone_tabs").assertIsDisplayed()
        composeRule.onNodeWithTag("phase50_one_click_infra_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("phase50_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase50_resources_list").assertIsDisplayed()

        composeRule.onNodeWithTag("phase50_tab_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase50_storage_cdn_list").assertIsDisplayed()

        composeRule.onNodeWithTag("phase50_tab_3").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase50_transcode_tv_list").assertIsDisplayed()

        composeRule.onNodeWithTag("phase50_tab_4").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase50_rights_cost_list").assertIsDisplayed()

        composeRule.onNodeWithTag("phase50_tab_5").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase50_emergency_shutdown_switch").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w1024dp-h720dp-land")
    fun tabletLayoutRendersNavigationRailAndSafeHealthCheck() {
        composeRule.setContent {
            DarkCinematicTheme {
                Phase50GlobalInfraScreen(
                    onBack = {},
                    onNavigateModule = {},
                    viewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("phase50_tablet_nav_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("phase50_safe_health_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phase50_snapshot_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
    }
}
