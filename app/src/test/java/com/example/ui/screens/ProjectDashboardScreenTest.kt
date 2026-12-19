package com.example.ui.screens

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.example.data.firestore.FirestoreMovieProject
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel.ProjectDashboardUiState
import com.example.ui.theme.DarkCinematicTheme
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProjectDashboardScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun projectDashboard_unauthenticated_showsSignInGateAndTriggersGoogleSignIn() {
        var signInClicked = false

        composeTestRule.setContent {
            DarkCinematicTheme {
                ProjectDashboardContent(
                    uiState = ProjectDashboardUiState.Unauthenticated,
                    isSignedIn = false,
                    userDisplayLabel = null,
                    activeProjectId = "",
                    isSaving = false,
                    statusMessage = null,
                    errorMessage = null,
                    onBack = {},
                    onGoogleSignIn = { signInClicked = true },
                    onSaveProject = { _, _ -> },
                    onContinueEditing = { _, _ -> },
                    onDeleteProject = {},
                    onSeedStarterProjects = {},
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("project_dashboard_auth_gate").assertIsDisplayed()
        composeTestRule.onNodeWithTag("project_dashboard_google_signin_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(signInClicked)
    }

    @Test
    fun projectDashboard_emptyState_allowsCreatingNewProjectAndSeedingStarters() {
        var createdProject: FirestoreMovieProject? = null
        var openAfterCreate = false
        var seedClicked = false

        composeTestRule.setContent {
            DarkCinematicTheme {
                ProjectDashboardContent(
                    uiState = ProjectDashboardUiState.Ready(emptyList()),
                    isSignedIn = true,
                    userDisplayLabel = "director@bikash.studio",
                    activeProjectId = "",
                    isSaving = false,
                    statusMessage = null,
                    errorMessage = null,
                    onBack = {},
                    onGoogleSignIn = {},
                    onSaveProject = { proj, openEditor ->
                        createdProject = proj
                        openAfterCreate = openEditor
                    },
                    onContinueEditing = { _, _ -> },
                    onDeleteProject = {},
                    onSeedStarterProjects = { seedClicked = true },
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("project_dashboard_list")
            .performScrollToNode(hasTestTag("project_dashboard_empty_card"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("project_dashboard_empty_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("empty_state_seed_starters_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertTrue(seedClicked)

        composeTestRule.onNodeWithTag("empty_state_create_project_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("project_editor_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("project_editor_title_input")
            .performScrollTo()
            .performTextReplacement("ECLIPSE OF KASHI")
        composeTestRule.onNodeWithTag("project_editor_synopsis_input")
            .performScrollTo()
            .performTextReplacement("Time-travel saga in ancient Varanasi.")
        composeTestRule.onNodeWithTag("project_editor_save_and_open_btn").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(createdProject)
        assertEquals("ECLIPSE OF KASHI", createdProject?.title)
        assertEquals("Time-travel saga in ancient Varanasi.", createdProject?.synopsis)
        assertTrue(openAfterCreate)
    }

    @Test
    fun projectDashboard_readyState_displaysRecentProjectsAndContinuesEditingOrDeletes() {
        val recentOne = FirestoreMovieProject(
            id = "proj_alpha",
            userId = "uid_1",
            projectId = "proj_alpha",
            title = "MAYAAVI: ULTRA",
            genre = "Science Fiction",
            status = "Active Production",
            videoQuality = "4K UHD Master",
            durationMinutes = 150L,
            scenesCount = 40L,
            completionPercent = 88L,
            synopsis = "Interdimensional epic.",
            updatedAt = Timestamp(Date(System.currentTimeMillis() - 120_000L))
        )
        val recentTwo = FirestoreMovieProject(
            id = "proj_beta",
            userId = "uid_1",
            projectId = "proj_beta",
            title = "NEON MONSOON",
            genre = "Cyberpunk Thriller",
            status = "Pre-Production",
            videoQuality = "4K 60fps HDR",
            durationMinutes = 112L,
            scenesCount = 24L,
            completionPercent = 30L,
            synopsis = "Rain-slicked Mumbai streets in 2095.",
            updatedAt = Timestamp(Date(System.currentTimeMillis() - 7_200_000L))
        )

        var resumedProjectId: String? = null
        var resumedTarget: AppScreen? = null
        var deletedId: String? = null

        composeTestRule.setContent {
            DarkCinematicTheme {
                ProjectDashboardContent(
                    uiState = ProjectDashboardUiState.Ready(listOf(recentOne, recentTwo)),
                    isSignedIn = true,
                    userDisplayLabel = "director@bikash.studio",
                    activeProjectId = "proj_alpha",
                    isSaving = false,
                    statusMessage = null,
                    errorMessage = null,
                    onBack = {},
                    onGoogleSignIn = {},
                    onSaveProject = { _, _ -> },
                    onContinueEditing = { proj, target ->
                        resumedProjectId = proj.resolvedId()
                        resumedTarget = target
                    },
                    onDeleteProject = { deletedId = it },
                    onSeedStarterProjects = {},
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Search filters down to proj_beta
        composeTestRule.onNodeWithTag("project_dashboard_search_input")
            .performScrollTo()
            .performTextReplacement("Monsoon")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("project_dashboard_list")
            .performScrollToNode(hasTestTag("project_dashboard_card_proj_beta"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("project_dashboard_card_proj_beta").assertIsDisplayed()
        composeTestRule.onNodeWithText("NEON MONSOON").assertIsDisplayed()

        // Continue editing launches editor workspace
        composeTestRule.onNodeWithTag("project_continue_btn_proj_beta")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("proj_beta", resumedProjectId)
        assertEquals(AppScreen.EDITOR, resumedTarget)

        // Open timeline shortcut
        composeTestRule.onNodeWithTag("project_open_timeline_btn_proj_beta")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppScreen.TIMELINE_EDITOR, resumedTarget)

        // Delete with confirmation dialog
        composeTestRule.onNodeWithTag("project_delete_btn_proj_beta")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("project_delete_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_delete_project_dialog_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("proj_beta", deletedId)
    }
}
