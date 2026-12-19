package com.example.premiere49

import android.app.Application
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import com.example.ui.screens.Phase49GlobalPremiereScreen
import kotlinx.coroutines.runBlocking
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
class Phase49GlobalPremiereScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: Application
    private lateinit var db: CinemaAppDatabase
    private lateinit var viewModelStore: ViewModelStore

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        viewModelStore = ViewModelStore()
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        db.close()
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : ViewModel> createScopedVm(cls: Class<T>, producer: () -> T): T {
        val factory = object : ViewModelProvider.Factory {
            override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = producer() as VM
        }
        return ViewModelProvider(viewModelStore, factory)[cls]
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port")
    fun phase49PhoneScreenRunsOneClickPremiereAndNavigatesBigScreenAndOwnerControl() {
        val engine = Phase49GlobalPremiereEngine(db, null)
        runBlocking { engine.ensureInitialized() }
        val vm = createScopedVm(Phase49GlobalPremiereViewModel::class.java) {
            Phase49GlobalPremiereViewModel(app, engine)
        }

        composeRule.setContent {
            MaterialTheme {
                Phase49GlobalPremiereScreen(onBack = {}, viewModel = vm)
            }
        }
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.plans.isNotEmpty() && !vm.uiState.value.isBusy
        }

        composeRule.onNodeWithTag("phase49_global_premiere_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("phase49_one_click_premiere_btn").assertIsDisplayed().performClick()
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.control.totalOneClickPremiereRuns >= 1 && !vm.uiState.value.isBusy
        }

        // Switch to Big-Screen TV Tab (index 1)
        composeRule.onNodeWithTag("phase49_tab_1").performClick()
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("phase49_tv_hero_showcase").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase49_tv_hero_showcase").assertIsDisplayed()
        composeRule.onNodeWithTag("phase49_tv_watchlist_btn").assertIsDisplayed().performClick()

        // Switch to Owner Control Tab (index 5)
        composeRule.onNodeWithTag("phase49_tab_5").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("phase49_emergency_suspend_switch").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase49_emergency_suspend_switch").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1024dp-h720dp-land")
    fun phase49TabletAndBigScreenDisplaysNavigationRailAndTerritories() {
        val engine = Phase49GlobalPremiereEngine(db, null)
        runBlocking { engine.ensureInitialized() }
        val vm = createScopedVm(Phase49GlobalPremiereViewModel::class.java) {
            Phase49GlobalPremiereViewModel(app, engine)
        }

        composeRule.setContent {
            MaterialTheme {
                Phase49GlobalPremiereScreen(onBack = {}, viewModel = vm)
            }
        }
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.territories.size == 10 && !vm.uiState.value.isBusy
        }

        composeRule.onNodeWithTag("phase49_navigation_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("phase49_rail_tab_2").performClick()
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("phase49_territory_card_IN").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase49_territory_card_IN").assertIsDisplayed()
    }
}
