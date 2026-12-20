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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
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

/** Stable split panes when space permits, native list-detail navigation otherwise. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun AdaptiveRecordScene(
    selectedId: Long?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    listContent: @Composable () -> Unit,
    hasActiveDialog: Boolean = false,
    /** Editors handle their own staggered entrance and exit, including Back. */
    instantDetail: Boolean = false,
    placeholderContent: (@Composable () -> Unit)? = null,
    onDualPaneChanged: ((Boolean) -> Unit)? = null,
    dualListContent: (@Composable () -> Unit)? = null,
    detailContent: @Composable (Long) -> Unit
) {
    var windowX by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(modifier.fillMaxSize().onGloballyPositioned { windowX = it.positionInWindow().x }) {
        val view = androidx.compose.ui.platform.LocalView.current
        val adaptiveInfo = currentWindowAdaptiveInfo()
        val plan = measuredContentPlan(maxWidth, maxHeight, false, windowX)
        val canShowBoth = plan.split
        LaunchedEffect(canShowBoth) {
            onDualPaneChanged?.invoke(canShowBoth)
        }

        if (canShowBoth) {
            // Side-by-side dual pane: keep the list pane mounted in a stable slot so switching
            // between placeholder, add pane, and detail records never disposes or replays the
            // list pane's animations (e.g., LinearWavyProgressIndicator or ContentEntrance).
            Row(modifier = Modifier.fillMaxSize()) {
                Box(Modifier.width(plan.left).fillMaxHeight()) {
                    (dualListContent ?: listContent)()
                }
                Spacer(Modifier.width(plan.gap))
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (selectedId != null) {
                        Box(Modifier.fillMaxSize().testTag("InspectionDetail")) {
                            detailContent(selectedId)
                        }
                    } else {
                        Box(
                            Modifier.fillMaxSize().testTag("InspectionPlaceholder"),
                            contentAlignment = if (placeholderContent != null) androidx.compose.ui.Alignment.TopCenter
                            else androidx.compose.ui.Alignment.Center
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
                defaultPanePreferredWidth = 400.dp
            )
            val strategy = rememberListDetailSceneStrategy<NavKey>(directive = directive)
            val stack = listOfNotNull<NavKey>(RecordList, selectedId?.let(::RecordDetail))

            val isImeVisible = WindowInsets.isImeVisible
            val backEnabled = (selectedId != null) && !hasActiveDialog && !instantDetail && !isImeVisible
            BackHandler(enabled = backEnabled) {
                onClose()
            }

            val instant: androidx.compose.animation.AnimatedContentTransitionScope<androidx.navigation3.scene.Scene<NavKey>>.() -> androidx.compose.animation.ContentTransform =
                { androidx.compose.animation.ContentTransform(androidx.compose.animation.EnterTransition.None, androidx.compose.animation.ExitTransition.None) }
            NavDisplay(
                modifier = Modifier.absolutePadding(left = plan.insetLeft, right = plan.insetRight),
                backStack = stack, onBack = onClose, sceneStrategy = strategy,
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
                            if (!hasActiveDialog && !instantDetail) SmallFloatingActionButton(onClick = { com.example.vibefinance.util.VibeHaptics.selection(view); onClose() },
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
