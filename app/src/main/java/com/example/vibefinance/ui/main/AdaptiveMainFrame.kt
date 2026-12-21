@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package com.example.vibefinance.ui.main

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.launch
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import kotlin.math.roundToInt
import com.example.vibefinance.R
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.common.ScrollBlurContainer
import com.example.vibefinance.ui.components.rememberCompletePressProgress
import com.example.vibefinance.ui.components.VibeFinanceIcon
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.util.VibeHaptics

val LocalMainWindowWidth = compositionLocalOf<androidx.compose.ui.unit.Dp?> { null }
internal val LocalMainWindowHeight = compositionLocalOf<androidx.compose.ui.unit.Dp?> { null }

/** Official Material navigation suite type for the current window (bar, medium bar or wide rail). */
val LocalNavigationSuiteType = compositionLocalOf { NavigationSuiteType.ShortNavigationBarCompact }

/**
 * Google's adaptive rule from `NavigationSuiteScaffoldDefaults.navigationSuiteType`:
 * compact width -> short bar; compact height or tabletop -> medium short bar (icon beside label);
 * otherwise -> collapsed wide navigation rail. Sized from the frame constraints so windowed and
 * flex-display hosts follow the space the app actually has.
 */
@Composable
internal fun rememberNavigationSuiteType(widthDp: Float, heightDp: Float): NavigationSuiteType {
    val posture = currentWindowAdaptiveInfo().windowPosture
    return remember(widthDp, heightDp, posture) {
        NavigationSuiteScaffoldDefaults.navigationSuiteType(
            WindowAdaptiveInfo(WindowSizeClass.BREAKPOINTS_V1.computeWindowSizeClass(widthDp, heightDp), posture)
        )
    }
}

/** The window selects navigation. Pages measure the remaining space after the rail. */
@Composable
internal fun AdaptiveMainFrame(
    selectedTab: TabItem,
    onSelect: (TabItem) -> Unit,
    onAddTransaction: () -> Unit = {},
    onAddSubscription: (() -> Unit)? = null,
    onAddAccount: (() -> Unit)? = null,
    onSettings: () -> Unit = {},
    onTogglePrivacy: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    onTriggerSync: (() -> Unit)? = null,
    isPrivacyHidden: Boolean = false,
    isDarkTheme: Boolean = false,
    isSyncing: Boolean = false,
    content: @Composable (Boolean) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val suiteType = rememberNavigationSuiteType(maxWidth.value, maxHeight.value)
        val useRail = suiteType == NavigationSuiteType.WideNavigationRailCollapsed

        // Root for M3 Expressive container transforms between pages.
        com.example.vibefinance.ui.motion.ExpressiveSharedTransitionRoot {
        CompositionLocalProvider(LocalMainWindowWidth provides maxWidth, LocalMainWindowHeight provides maxHeight, LocalNavigationSuiteType provides suiteType) {
            Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow)) {
                val motion = LocalExperience.current.motion
                androidx.compose.animation.AnimatedVisibility(
                    visible = useRail,
                    enter = when (motion) {
                        MotionLevel.FULL -> expandHorizontally(VibeMotion.defaultSpatial(), Alignment.Start) + fadeIn(VibeMotion.defaultEffects())
                        MotionLevel.REDUCED -> fadeIn(VibeMotion.fastEffects())
                        MotionLevel.MINIMAL -> EnterTransition.None
                    },
                    exit = when (motion) {
                        MotionLevel.FULL -> shrinkHorizontally(VibeMotion.defaultSpatial(), Alignment.Start) + fadeOut(VibeMotion.fastEffects())
                        MotionLevel.REDUCED -> fadeOut(VibeMotion.fastEffects())
                        MotionLevel.MINIMAL -> ExitTransition.None
                    }
                ) {
                    val railView = LocalView.current
                    val focus = LocalFocusManager.current
                    val dialogWindow = generateSequence(railView) { it.parent as? android.view.View }
                        .filterIsInstance<DialogWindowProvider>().firstOrNull()?.window
                    val darkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f

                    // Match system bar theming
                    SideEffect {
                        dialogWindow?.let { window ->
                            window.navigationBarColor = android.graphics.Color.TRANSPARENT
                            if (android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
                            androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                                isAppearanceLightStatusBars = !darkSurface
                                isAppearanceLightNavigationBars = !darkSurface
                            }
                        }
                    }

                    // The rail surface stays edge-to-edge behind the system bars; only its
                    // controls are inset, matching WideNavigationRailDefaults.windowInsets.
                    Surface(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))
                            .width(72.dp)
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) false else when (event.key) {
                                    Key.DirectionDown -> focus.moveFocus(FocusDirection.Next)
                                    Key.DirectionUp -> focus.moveFocus(FocusDirection.Previous)
                                    else -> false
                                }
                            },
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                      BoxWithConstraints(
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                      ) {
                        val compact = maxHeight < 660.dp
                        val railHeight = maxHeight
                        val scroll = rememberScrollState()
                        ScrollBlurContainer(scroll, Modifier.fillMaxSize(), vertical = true, tagPrefix = "Rail") { edges ->
                            Column(
                                modifier = edges.fillMaxWidth().verticalScroll(scroll)
                                    .heightIn(min = railHeight).testTag("MainNavigationRail")
                                    .padding(vertical = if (compact) 6.dp else 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                RailHeader(selectedTab, compact,
                                    onAddTransaction, onAddSubscription, onAddAccount)
                                Spacer(Modifier.height(8.dp))
                                Spacer(Modifier.weight(1f))
                                RailDestinations(selectedTab, compact, onSelect)
                                Spacer(Modifier.height(8.dp))
                                Spacer(Modifier.weight(1f))
                                RailUtilities(
                                    isPrivacyHidden, isDarkTheme, isSyncing,
                                    onTogglePrivacy, onToggleTheme, onTriggerSync, onSettings
                                )
                            }
                        }
                      }
                    }
                }

                if (useRail) {
                    Box(Modifier.fillMaxHeight().width(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)))
                }
                // Keep one content instance while the navigation breakpoint changes.
                Box(
                    Modifier.weight(1f).fillMaxHeight().then(
                        if (useRail) Modifier.testTag("MainContentContainer")
                            .background(MaterialTheme.colorScheme.surface)
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End))
                        else Modifier
                    )
                ) { content(useRail) }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RailTooltip(label: String, content: @Composable () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.End),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
        content = content
    )
}

@Composable
private fun RailHeader(
    tab: TabItem,
    compact: Boolean,
    onTransaction: () -> Unit,
    onSubscription: (() -> Unit)?,
    onAccount: (() -> Unit)?
) {
    Box(
        Modifier.size(if (compact) 34.dp else 40.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
            .testTag("RailAppLogo"),
        contentAlignment = Alignment.Center
    ) {
        VibeFinanceIcon(size = if (compact) 26.dp else 30.dp, showBackground = false)
    }
    Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
    val (label, action) = when (tab) {
        TabItem.RECURRING -> R.string.btn_add_subscription to onSubscription
        TabItem.ACCOUNTS -> R.string.btn_add_account to onAccount
        else -> R.string.analytics_add_transaction to onTransaction
    }
    val description = stringResource(if (action == null) R.string.analytics_add_transaction else label)
    val interactions = remember { MutableInteractionSource() }
    val press = rememberCompletePressProgress(interactions,
        pressSpec = VibeMotion.fastSpatial(), releaseSpec = VibeMotion.defaultSpatial())
    RailTooltip(description) {
        FloatingActionButton(
            onClick = action ?: onTransaction,
            interactionSource = interactions,
            shape = RoundedCornerShape(androidx.compose.ui.unit.lerp(16.dp, 12.dp, press.value.coerceIn(0f, 1f))),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 0.dp, pressedElevation = 2.dp),
            modifier = Modifier.size(if (compact) 44.dp else 48.dp)
                .graphicsLayer { scaleX = 1f - 0.03f * press.value; scaleY = scaleX }
                .testTag("RailAddTransaction")
        ) {
            Icon(ImageVector.vectorResource(R.drawable.ms_add_outlined), description, Modifier.size(24.dp))
        }
    }
}

@Composable
private fun RailDestinations(selectedTab: TabItem, compact: Boolean, onSelect: (TabItem) -> Unit) {
    val tabs = listOf(
        TabItem.HOME to Triple(
            R.string.nav_daily,
            ImageVector.vectorResource(R.drawable.ms_today_filled),
            ImageVector.vectorResource(R.drawable.ms_today_outlined)
        ),
        TabItem.ACCOUNTS to Triple(
            R.string.nav_assets,
            ImageVector.vectorResource(R.drawable.ms_wallet_filled),
            ImageVector.vectorResource(R.drawable.ms_wallet_outlined)
        ),
        TabItem.RECURRING to Triple(
            R.string.nav_recurring,
            ImageVector.vectorResource(R.drawable.ms_event_repeat_filled),
            ImageVector.vectorResource(R.drawable.ms_event_repeat_outlined)
        ),
        TabItem.HISTORY to Triple(
            R.string.nav_history,
            ImageVector.vectorResource(R.drawable.ms_receipt_long_filled),
            ImageVector.vectorResource(R.drawable.ms_receipt_long_outlined)
        )
    )
    val triggers = remember { mutableStateMapOf<TabItem, Int>() }
    val motion = LocalExperience.current.motion
    val colors = MaterialTheme.colorScheme
    val full = motion == MotionLevel.FULL
    val extra = with(LocalDensity.current) { (20.sp.toDp() - 20.dp).coerceAtLeast(0.dp) }
    val slot = (if (compact) 56.dp else 80.dp) + extra
    val sources = remember { TabItem.entries.associateWith { MutableInteractionSource() } }
    val press = rememberCompletePressProgress(sources.getValue(selectedTab), enabled = full,
        pressSpec = VibeMotion.fastSpatial(), releaseSpec = VibeMotion.defaultSpatial())
    val activeIndex = tabs.indexOfFirst { it.first == selectedTab }
    Box(Modifier.fillMaxWidth().height(slot * tabs.size).selectableGroup()) {
        RailIndicator(activeIndex, slot, full, press)
        Column(Modifier.fillMaxWidth()) {
            tabs.forEach { (tab, info) ->
                val title = stringResource(info.first)
                val active = selectedTab == tab
                val reveal = remember { BringIntoViewRequester() }
                if (active) {
                    LaunchedEffect(tab, compact, extra) { reveal.bringIntoView() }
                }
                RailTooltip(title) {
                    WideNavigationRailItem(
                        selected = active,
                        onClick = {
                            triggers[tab] = (triggers[tab] ?: 0) + 1
                            onSelect(tab)
                        },
                        interactionSource = sources.getValue(tab),
                        colors = WideNavigationRailItemDefaults.colors(
                            selectedIndicatorColor = Color.Transparent,
                            selectedIconColor = colors.onSecondaryContainer,
                            selectedTextColorTopIconPosition = colors.primary
                        ),
                        indicatorPadding = PaddingValues(0.dp),
                        icon = {
                            Box(Modifier.size(24.dp).clearAndSetSemantics { }) {
                                BottomNavigationIcon(tab, active, title, info.second, info.third, triggers[tab] ?: 0)
                            }
                        },
                        label = {
                            Text(title, maxLines = 1,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                autoSize = TextAutoSize.StepBased(10.sp, 12.sp))
                        },
                        railExpanded = false,
                        modifier = Modifier.fillMaxWidth().height(slot)
                            .bringIntoViewRequester(reveal).pointerHoverIcon(PointerIcon.Hand).testTag("RailNav_${tab.name}")
                    )
                }
            }
        }
    }
}

/** LingUBible's leading edge arrives first, stretching one indicator in the travel direction. */
@Composable
private fun BoxScope.RailIndicator(index: Int, slot: Dp, full: Boolean, press: State<Float>) {
    val travel = updateTransition(index, label = "Rail selection")
    val top = travel.animateFloat({
        if (!full) snap() else if (targetState < initialState) VibeMotion.fastSpatial() else VibeMotion.defaultSpatial()
    }, label = "Rail top") { it.toFloat() }
    val bottom = travel.animateFloat({
        if (!full) snap() else if (targetState > initialState) VibeMotion.fastSpatial() else VibeMotion.defaultSpatial()
    }, label = "Rail bottom") { it.toFloat() }
    val height = 34.dp
    Box(Modifier.align(Alignment.TopCenter)
        .offset {
            val center = (top.value + bottom.value) * 0.5f * slot.roundToPx()
            IntOffset(0, (center + (slot.roundToPx() - height.roundToPx()) / 2f - 10.dp.toPx()).roundToInt())
        }
        .size(56.dp, height)
        .graphicsLayer {
            val stretch = ((bottom.value - top.value) * slot.toPx()).coerceIn(0f, 44.dp.toPx())
            scaleY = 1f + stretch / size.height.coerceAtLeast(1f)
            scaleX = 1f - press.value * 0.03f
            shape = RoundedCornerShape(androidx.compose.ui.unit.lerp(height / 2, 12.dp, press.value.coerceIn(0f, 1f)))
            clip = true
        }
        .background(MaterialTheme.colorScheme.secondaryContainer)
        .testTag("RailActiveIndicatorPill"))
}

@Composable
private fun RailUtilities(
    hidden: Boolean,
    dark: Boolean,
    syncing: Boolean,
    onPrivacy: (() -> Unit)?,
    onTheme: (() -> Unit)?,
    onSync: (() -> Unit)?,
    onSettings: () -> Unit
) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val motion = LocalExperience.current.motion
    val scope = rememberCoroutineScope()
    val privacyBlink = remember { Animatable(1f) }
    val settingsRotation = remember { Animatable(0f) }
    val themeRotation by animateFloatAsState(
        targetValue = if (dark) 180f else 0f,
        animationSpec = if (motion == MotionLevel.MINIMAL) snap() else VibeMotion.defaultSpatial(),
        label = "railThemeRotation"
    )
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        modifier = Modifier.width(48.dp).testTag("RailUtilities")
    ) {
        Column(Modifier.padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (onPrivacy != null) {
                val label = stringResource(if (hidden) R.string.privacy_show_amounts else R.string.privacy_hide_amounts)
                RailUtility("RailTogglePrivacy", label, {
                    VibeHaptics.selection(view)
                    if (motion == MotionLevel.FULL) {
                        scope.launch {
                            privacyBlink.animateTo(0.25f, VibeMotion.fastSpatial())
                            privacyBlink.animateTo(1f, VibeMotion.defaultSpatial())
                        }
                    }
                    onPrivacy()
                }, active = hidden) {
                    Icon(
                        ImageVector.vectorResource(if (hidden) R.drawable.ms_visibility_off_outlined else R.drawable.ms_visibility_outlined),
                        label,
                        modifier = Modifier.graphicsLayer { scaleY = privacyBlink.value }
                    )
                }
            }
            if (onTheme != null) {
                val label = stringResource(if (dark) R.string.theme_light else R.string.theme_dark)
                RailUtility("RailToggleTheme", label, { VibeHaptics.selection(view); onTheme() }) {
                    Icon(
                        ImageVector.vectorResource(if (dark) R.drawable.ms_light_mode_outlined else R.drawable.ms_dark_mode_outlined),
                        label,
                        modifier = Modifier.graphicsLayer { rotationZ = themeRotation }
                    )
                }
            }
            if (onSync != null) {
                val label = stringResource(R.string.google_drive_sync_title)
                RailUtility("RailGoogleDriveSync", label, { VibeHaptics.lightTick(view); onSync() }, enabled = !syncing) {
                    com.example.vibefinance.ui.components.SyncStatusIndicator(syncing, contentDescription = label)
                }
            }
            if (onPrivacy != null || onTheme != null || onSync != null) {
                HorizontalDivider(Modifier.width(24.dp), color = colors.outlineVariant.copy(alpha = 0.55f))
            }
            val label = stringResource(R.string.settings_title)
            RailUtility("RailSettings", label, {
                if (motion == MotionLevel.FULL) {
                    scope.launch {
                        settingsRotation.animateTo(settingsRotation.value + 45f, VibeMotion.fastSpatial())
                    }
                }
                onSettings()
            }) {
                Icon(
                    ImageVector.vectorResource(R.drawable.ms_settings_outlined),
                    label,
                    modifier = Modifier.graphicsLayer { rotationZ = settingsRotation.value }
                )
            }
        }
    }
}

@Composable
private fun RailUtility(
    tag: String,
    label: String,
    onClick: () -> Unit,
    active: Boolean = false,
    enabled: Boolean = true,
    icon: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        if (active) colors.secondaryContainer else Color.Transparent,
        if (LocalExperience.current.motion == MotionLevel.MINIMAL) snap() else VibeMotion.defaultEffects(),
        label = "Rail utility state"
    )
    RailTooltip(label) {
        Box(
            Modifier.size(48.dp)
                .testTag(tag).pointerHoverIcon(PointerIcon.Hand)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            // Concentric inner pill (20dp radius inside 24dp dock with 4dp optical inset).
            Box(
                Modifier.size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(fill),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides
                    if (active) colors.onSecondaryContainer else colors.onSurfaceVariant) {
                    icon()
                }
            }
        }
    }
}
