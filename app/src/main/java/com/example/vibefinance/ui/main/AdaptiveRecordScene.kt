package com.example.vibefinance.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable
import com.example.vibefinance.R

@Serializable private data object RecordList : NavKey
@Serializable private data class RecordDetail(val id: Long) : NavKey

/** The native SceneStrategy owns both single-pane navigation and wide list-detail motion. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun AdaptiveRecordScene(
    selectedId: Long?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    listContent: @Composable () -> Unit,
    hasActiveDialog: Boolean = false,
    /**
     * True while an add/edit page owns the detail pane: it brings its own container transform (or
     * card flight), so the pane switches without the default cross-fade underneath it.
     */
    instantDetail: Boolean = false,
    placeholderContent: (@Composable () -> Unit)? = null,
    onDualPaneChanged: ((Boolean) -> Unit)? = null,
    detailContent: @Composable (Long) -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val view = androidx.compose.ui.platform.LocalView.current
        val adaptiveInfo = currentWindowAdaptiveInfo()
        val verticalSeparatingHinge = adaptiveInfo.windowPosture.hingeList.firstOrNull { it.isSeparating && it.isVertical }
        val canShowBoth = verticalSeparatingHinge != null || maxWidth >= 724.dp
        LaunchedEffect(canShowBoth) {
            onDualPaneChanged?.invoke(canShowBoth)
        }

        val preferredListWidth = if (canShowBoth && maxWidth < 800.dp) 340.dp else 400.dp
        if (canShowBoth) {
            // Side-by-side dual pane: keep the list pane mounted in a stable slot so switching
            // between placeholder, add pane, and detail records never disposes or replays the
            // list pane's animations (e.g., LinearWavyProgressIndicator or ContentEntrance).
            Row(modifier = Modifier.fillMaxSize()) {
                val leftPaneModifier = if (verticalSeparatingHinge != null) {
                    Modifier.weight(1f).fillMaxHeight()
                } else {
                    Modifier.width(preferredListWidth).fillMaxHeight()
                }
                Box(modifier = leftPaneModifier) {
                    listContent()
                }
                if (verticalSeparatingHinge == null) {
                    Spacer(modifier = Modifier.width(16.dp))
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (selectedId != null) {
                        Box(Modifier.fillMaxSize().testTag("InspectionDetail")) {
                            detailContent(selectedId)
                        }
                    } else {
                        Box(
                            Modifier.fillMaxSize().testTag("InspectionPlaceholder"),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) {
                            if (placeholderContent != null) placeholderContent()
                            else Text(stringResource(R.string.adaptive_choose_record))
                        }
                    }
                }
            }
        } else {
            val directive = calculatePaneScaffoldDirective(adaptiveInfo).copy(
                maxHorizontalPartitions = 1,
                maxVerticalPartitions = 1,
                horizontalPartitionSpacerSize = 16.dp,
                defaultPanePreferredWidth = preferredListWidth
            )
            val strategy = rememberListDetailSceneStrategy<NavKey>(directive = directive)
            val stack = listOfNotNull<NavKey>(RecordList, selectedId?.let(::RecordDetail))

            val isImeVisible = WindowInsets.isImeVisible
            val backEnabled = (selectedId != null) && !hasActiveDialog && !isImeVisible
            BackHandler(enabled = backEnabled) {
                onClose()
            }

            val instant: androidx.compose.animation.AnimatedContentTransitionScope<androidx.navigation3.scene.Scene<NavKey>>.() -> androidx.compose.animation.ContentTransform =
                { androidx.compose.animation.ContentTransform(androidx.compose.animation.EnterTransition.None, androidx.compose.animation.ExitTransition.None) }
            NavDisplay(backStack = stack, onBack = onClose, sceneStrategy = strategy,
                transitionSpec = if (instantDetail) instant else androidx.navigation3.ui.defaultTransitionSpec(),
                popTransitionSpec = if (instantDetail) instant else androidx.navigation3.ui.defaultPopTransitionSpec(),
                entryProvider = entryProvider {
                    entry<RecordList>(metadata = ListDetailSceneStrategy.listPane(detailPlaceholder = {
                        Box(Modifier.fillMaxSize().testTag("InspectionPlaceholder"), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            if (placeholderContent != null) placeholderContent()
                            else Text(stringResource(R.string.adaptive_choose_record))
                        }
                    })) { listContent() }
                    entry<RecordDetail>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
                        Box(Modifier.fillMaxSize().testTag("InspectionDetail")) {
                            detailContent(key.id)
                            SmallFloatingActionButton(onClick = { com.example.vibefinance.util.VibeHaptics.selection(view); onClose() },
                                modifier = Modifier.align(androidx.compose.ui.Alignment.BottomStart)
                                    .padding(16.dp).navigationBarsPadding().testTag("InspectionBack")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.adaptive_back_to_list))
                            }
                        }
                    }
                })
        }
    }
}
