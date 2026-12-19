package com.example.brain48

import android.app.Application
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import com.example.finance47.Phase47FinanceEngine
import com.example.finance47.Phase47FinanceViewModel
import com.example.gpucost45.Phase45GpuGrantsEngine
import com.example.gpucost45.Phase45GpuGrantsViewModel
import com.example.ui.screens.Phase45GpuGrantsScreen
import com.example.ui.screens.Phase47FinanceScreen
import com.example.ui.screens.Phase48CompanyBrainScreen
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
class Phases45To48ScreensTest {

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
    fun phase45PhoneScreenRendersAndRunsEligibilityCheck() {
        val engine = Phase45GpuGrantsEngine(db, null)
        runBlocking { engine.ensureInitialized() }
        val vm = createScopedVm(Phase45GpuGrantsViewModel::class.java) {
            Phase45GpuGrantsViewModel(app, engine)
        }

        composeRule.setContent {
            MaterialTheme {
                Phase45GpuGrantsScreen(onBack = {}, viewModel = vm)
            }
        }
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.opportunities.isNotEmpty() && !vm.uiState.value.isBusy
        }
        composeRule.onNodeWithTag("phase45_gpu_grants_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("phase45_verify_eligibility_btn").assertIsDisplayed().performClick()
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !vm.uiState.value.isBusy
        }
        composeRule.onNodeWithTag("phase45_tab_3").performClick()
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("phase45_emergency_stop_switch").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase45_emergency_stop_switch").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1024dp-h720dp-land")
    fun phase47TabletScreenShowsNavigationRailAndRunsSandboxVerification() {
        val engine = Phase47FinanceEngine(db, null)
        runBlocking { engine.ensureInitialized() }
        val vm = createScopedVm(Phase47FinanceViewModel::class.java) {
            Phase47FinanceViewModel(app, engine)
        }

        composeRule.setContent {
            MaterialTheme {
                Phase47FinanceScreen(onBack = {}, viewModel = vm)
            }
        }
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.gateways.isNotEmpty() && !vm.uiState.value.isBusy
        }
        composeRule.onNodeWithTag("phase47_navigation_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("phase47_run_sandbox_btn").assertIsDisplayed().performClick()
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.ledger.isNotEmpty() && !vm.uiState.value.isBusy
        }
        composeRule.onNodeWithTag("phase47_rail_tab_1").performClick()
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("phase47_gw_cashfree").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase47_gw_cashfree").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port")
    fun phase48PhoneScreenRendersOneClickActionsAnd16Departments() {
        val engine = Phase48CompanyBrainEngine(db, null)
        runBlocking { engine.ensureInitialized() }
        val vm = createScopedVm(Phase48CompanyBrainViewModel::class.java) {
            Phase48CompanyBrainViewModel(app, engine)
        }

        composeRule.setContent {
            MaterialTheme {
                Phase48CompanyBrainScreen(onBack = {}, viewModel = vm)
            }
        }
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.departments.size == 16 && !vm.uiState.value.isBusy
        }
        composeRule.onNodeWithTag("phase48_company_brain_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("phase48_action_START_COMPANY_OPERATIONS").assertIsDisplayed()
        composeRule.onNodeWithTag("phase48_tab_2").performClick()
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("phase48_dept_DEPT_01_FILM_CEO").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("phase48_dept_DEPT_01_FILM_CEO").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1024dp-h720dp-land")
    fun phase48TabletScreenDisplaysNavigationRail() {
        val engine = Phase48CompanyBrainEngine(db, null)
        runBlocking { engine.ensureInitialized() }
        val vm = createScopedVm(Phase48CompanyBrainViewModel::class.java) {
            Phase48CompanyBrainViewModel(app, engine)
        }

        composeRule.setContent {
            MaterialTheme {
                Phase48CompanyBrainScreen(onBack = {}, viewModel = vm)
            }
        }
        composeRule.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.departments.size == 16 && !vm.uiState.value.isBusy
        }
        composeRule.onNodeWithTag("phase48_navigation_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("phase48_rail_tab_0").assertIsDisplayed()
    }
}
