package com.example.ui.screens.movietransform73

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.movietransform73.MovieTransformationViewModel
import com.example.movietransform73.TransformJobStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieTransformationStudioScreen(
    onBack: () -> Unit,
    onOpenStudioRoute: (String) -> Unit,
    transformViewModel: MovieTransformationViewModel = viewModel()
) {
    val state by transformViewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(onBack = onBack)

    val tabs = listOf(
        stringResource(R.string.m73_tab_import),
        stringResource(R.string.m73_tab_characters),
        stringResource(R.string.m73_tab_motion_voice),
        stringResource(R.string.m73_tab_render_vfx)
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("m73_studio_screen"),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("m73_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.m73_cd_back)
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.m73_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.m73_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { transformViewModel.undo() },
                        enabled = state.canUndo,
                        modifier = Modifier.testTag("m73_undo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = stringResource(R.string.m73_cd_undo)
                        )
                    }
                    IconButton(
                        onClick = { transformViewModel.redo() },
                        enabled = state.canRedo,
                        modifier = Modifier.testTag("m73_redo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = stringResource(R.string.m73_cd_redo)
                        )
                    }
                    IconButton(
                        onClick = { transformViewModel.createNewProject() },
                        modifier = Modifier.testTag("m73_new_project_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircleOutline,
                            contentDescription = stringResource(R.string.m73_cd_new_project)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                StatusBanner(
                    jobStatus = state.jobStatus,
                    statusMessage = state.statusMessage,
                    progress = state.progressFraction,
                    safetyAllowed = state.safetyResult.isAllowed,
                    blockerCount = state.safetyResult.blockers.size,
                    errorMessage = state.errorMessage,
                    onDismissError = { transformViewModel.clearError() }
                )

                PrimaryScrollableTabRow(
                    selectedTabIndex = state.selectedTabIndex,
                    edgePadding = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = state.selectedTabIndex == index,
                            onClick = { transformViewModel.selectTab(index) },
                            text = { Text(title, maxLines = 1) },
                            modifier = Modifier.testTag("m73_tab_$index")
                        )
                    }
                }

                when (state.selectedTabIndex) {
                    0 -> MovieTransformImportTab(
                        state = state,
                        viewModel = transformViewModel
                    )
                    1 -> MovieTransformCharacterTab(
                        state = state,
                        viewModel = transformViewModel
                    )
                    2 -> MovieTransformMotionVoiceTab(
                        state = state,
                        viewModel = transformViewModel
                    )
                    else -> MovieTransformRenderAndVfxTab(
                        state = state,
                        viewModel = transformViewModel,
                        onOpenStudioRoute = onOpenStudioRoute
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusBanner(
    jobStatus: TransformJobStatus,
    statusMessage: String,
    progress: Float,
    safetyAllowed: Boolean,
    blockerCount: Int,
    errorMessage: String?,
    onDismissError: () -> Unit
) {
    val isBusy = jobStatus == TransformJobStatus.IMPORTING ||
        jobStatus == TransformJobStatus.ANALYZING ||
        jobStatus == TransformJobStatus.PLANNING_AI ||
        jobStatus == TransformJobStatus.RENDERING_LOCAL ||
        jobStatus == TransformJobStatus.EXPORTING_GALLERY

    Surface(
        color = if (errorMessage != null) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (safetyAllowed && errorMessage == null) Icons.Default.Shield else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (errorMessage != null) {
                        MaterialTheme.colorScheme.error
                    } else if (safetyAllowed) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.tertiary
                    },
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (errorMessage != null) errorMessage else statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (errorMessage != null) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (safetyAllowed) {
                            "Safety Gate: PASSED • INR 0.00 Cap • Synthetic Label ON"
                        } else {
                            "Safety Gate: $blockerCount item(s) required before AI Plan / Render"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (errorMessage != null) {
                    IconButton(
                        onClick = onDismissError,
                        modifier = Modifier.testTag("m73_dismiss_error_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss error"
                        )
                    }
                }
            }
            if (isBusy) {
                Spacer(Modifier.height(6.dp))
                if (progress > 0f && progress < 1f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
