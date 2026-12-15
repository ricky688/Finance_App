package com.example.vibefinance.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import com.example.vibefinance.R
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.components.AppButtonDefaults
import com.example.vibefinance.ui.components.CompletePressButton
import com.example.vibefinance.ui.components.CompletePressFilledTonalButton
import com.example.vibefinance.ui.components.CompletePressTextButton
import com.example.vibefinance.ui.components.MarkdownContent
import com.example.vibefinance.ui.components.postPressIconBounce
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.util.AppUpdateChannel
import com.example.vibefinance.util.GitHubUpdateChecker
import com.example.vibefinance.util.GitHubUpdateResult
import com.example.vibefinance.util.InAppSelfUpdater
import com.example.vibefinance.util.SelfUpdateState
import com.example.vibefinance.util.VibeHaptics
import com.example.vibefinance.util.appUpdateChannel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AboutUpdatesSection(
    appPackage: PackageInfo,
    expanded: Boolean,
    onToggle: () -> Unit,
    channelOverride: AppUpdateChannel? = null,
    checkForUpdates: suspend (Long) -> GitHubUpdateResult = { GitHubUpdateChecker.check(it) },
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val minimalMotion = LocalExperience.current.motion == MotionLevel.MINIMAL
    val code = PackageInfoCompat.getLongVersionCode(appPackage)
    val channel = channelOverride ?: remember(context) { installedUpdateChannel(context) }
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<GitHubUpdateResult?>(null) }
    var selfUpdateState by remember { mutableStateOf<SelfUpdateState>(SelfUpdateState.Idle) }
    var openFailed by remember { mutableStateOf(false) }
    val actionModifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)

    SettingsSectionContainer(
        title = stringResource(R.string.update_about),
        icon = Icons.Filled.Info,
        expanded = expanded,
        onToggle = onToggle,
        contentHorizontalPadding = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = if (minimalMotion) snap() else VibeMotion.defaultSpatial()
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                stringResource(R.string.update_installed_version, appPackage.versionName.orEmpty(), code),
                style = MaterialTheme.typography.bodyMedium
            )
            when (channel) {
                AppUpdateChannel.GITHUB -> {
                    val status = when (val latest = result) {
                        is GitHubUpdateResult.Available -> stringResource(R.string.update_available, latest.version)
                        is GitHubUpdateResult.Current -> stringResource(R.string.update_current)
                        GitHubUpdateResult.NoStableRelease -> stringResource(R.string.update_no_stable)
                        GitHubUpdateResult.InvalidRelease -> stringResource(R.string.update_invalid_release)
                        GitHubUpdateResult.Unavailable -> stringResource(R.string.update_unavailable)
                        null -> null
                    }
                    AnimatedVisibility(
                        visible = checking,
                        enter = if (minimalMotion) EnterTransition.None else fadeIn(VibeMotion.fastEffects()) + expandVertically(VibeMotion.defaultSpatial()),
                        exit = if (minimalMotion) ExitTransition.None else fadeOut(VibeMotion.fastEffects()) + shrinkVertically(VibeMotion.fastSpatial()),
                    ) {
                        LinearWavyProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .testTag("AboutUpdateCheckingBar"),
                            amplitude = if (minimalMotion) 0f else 1f
                        )
                    }
                    AnimatedVisibility(
                        visible = status != null && !checking,
                        enter = if (minimalMotion) EnterTransition.None else fadeIn(VibeMotion.fastEffects()) + expandVertically(VibeMotion.defaultSpatial()),
                        exit = if (minimalMotion) ExitTransition.None else fadeOut(VibeMotion.fastEffects()) + shrinkVertically(VibeMotion.fastSpatial()),
                    ) {
                        val currentResult = result
                        if (status != null) {
                            val (statusIcon, statusContainer, statusTint) = when (currentResult) {
                                is GitHubUpdateResult.Available -> Triple(
                                    Icons.Filled.NewReleases,
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.primary
                                )
                                is GitHubUpdateResult.Current -> Triple(
                                    Icons.Filled.CheckCircle,
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.secondary
                                )
                                else -> Triple(
                                    Icons.Filled.ErrorOutline,
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme.error
                                )
                            }
                            UpdateStatusBanner(
                                message = status,
                                icon = statusIcon,
                                containerColor = statusContainer,
                                iconTint = statusTint,
                                modifier = Modifier.testTag("AboutUpdateStatusBanner")
                            )
                        }
                    }
                    val changelogPair: Pair<String, String>? = when (val r = result) {
                        is GitHubUpdateResult.Available -> r.version to r.notes
                        is GitHubUpdateResult.Current -> r.version to r.notes
                        else -> null
                    }?.takeIf { it.second.isNotBlank() }

                    AnimatedVisibility(
                        visible = changelogPair != null && !checking,
                        enter = if (minimalMotion) EnterTransition.None else fadeIn(VibeMotion.fastEffects()) + expandVertically(VibeMotion.defaultSpatial()),
                        exit = if (minimalMotion) ExitTransition.None else fadeOut(VibeMotion.fastEffects()) + shrinkVertically(VibeMotion.fastSpatial()),
                    ) {
                        if (changelogPair != null) {
                            val (ver, notes) = changelogPair
                            val isLongChangelog = remember(notes) {
                                notes.length > 260 || notes.count { it == '\n' } >= 5
                            }
                            var changelogExpanded by remember(ver, notes) { mutableStateOf(false) }
                            val chevronRotation by animateFloatAsState(
                                targetValue = if (changelogExpanded) 180f else 0f,
                                animationSpec = if (minimalMotion) snap() else VibeMotion.fastSpatial(),
                                label = "changelogExpandChevron"
                            )
                            val cardColor = MaterialTheme.colorScheme.surfaceContainerLow
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = cardColor,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().testTag("AboutUpdateChangelogCard")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp)
                                        .animateContentSize(
                                            animationSpec = if (minimalMotion) snap() else VibeMotion.defaultSpatial()
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (ver.isNotBlank()) stringResource(R.string.update_changelog_title_version, ver)
                                            else stringResource(R.string.update_changelog_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val collapsed = isLongChangelog && !changelogExpanded
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (collapsed) Modifier.heightIn(max = 160.dp).clipToBounds()
                                                else Modifier
                                            )
                                    ) {
                                        MarkdownContent(
                                            markdown = notes,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("AboutUpdateChangelogMarkdown")
                                        )
                                        if (collapsed) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .height(44.dp)
                                                    .background(
                                                        Brush.verticalGradient(
                                                            colors = listOf(Color.Transparent, cardColor)
                                                        )
                                                    )
                                            )
                                        }
                                    }
                                    if (isLongChangelog) {
                                        CompletePressTextButton(
                                            onClick = {
                                                VibeHaptics.selection(view)
                                                changelogExpanded = !changelogExpanded
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 40.dp)
                                                .testTag("AboutUpdateChangelogToggle")
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    if (changelogExpanded) R.string.update_changelog_collapse
                                                    else R.string.update_changelog_expand
                                                )
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Filled.ExpandMore,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .graphicsLayer { rotationZ = chevronRotation }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val available = result as? GitHubUpdateResult.Available
                    AnimatedVisibility(
                        visible = available != null && !checking,
                        enter = if (minimalMotion) EnterTransition.None else fadeIn(VibeMotion.fastEffects()) + expandVertically(VibeMotion.defaultSpatial()),
                        exit = if (minimalMotion) ExitTransition.None else fadeOut(VibeMotion.fastEffects()) + shrinkVertically(VibeMotion.fastSpatial()),
                    ) {
                        if (available != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (InAppSelfUpdater.isSupported && available.downloadUrl != null) {
                                    val isDownloading = selfUpdateState is SelfUpdateState.Downloading ||
                                        selfUpdateState is SelfUpdateState.Verifying
                                    if (selfUpdateState is SelfUpdateState.Downloading) {
                                        val pct = (selfUpdateState as SelfUpdateState.Downloading).progress
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = stringResource(R.string.update_downloading_progress, (pct * 100f).roundToInt()),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            LinearWavyProgressIndicator(
                                                progress = { pct.coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                                amplitude = { if (minimalMotion) 0f else WavyProgressIndicatorDefaults.indicatorAmplitude(it) }
                                            )
                                        }
                                    } else if (selfUpdateState is SelfUpdateState.Verifying) {
                                        Text(
                                            text = stringResource(R.string.update_verifying_apk),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else if (selfUpdateState is SelfUpdateState.PermissionRequired) {
                                        UpdateStatus(stringResource(R.string.update_install_permission_hint))
                                        CompletePressFilledTonalButton(
                                            modifier = actionModifier,
                                            shapes = AppButtonDefaults.shapes(),
                                            onClick = {
                                                VibeHaptics.selection(view)
                                                InAppSelfUpdater.openInstallPermissionSettings(context)
                                            }
                                        ) {
                                            Text(stringResource(R.string.update_open_install_permission))
                                        }
                                    } else if (selfUpdateState is SelfUpdateState.Failed) {
                                        UpdateStatus(stringResource(R.string.update_download_failed))
                                    }
                                    CompletePressButton(
                                        modifier = actionModifier.testTag("AboutDownloadAndInstallButton"),
                                        enabled = !isDownloading,
                                        shapes = AppButtonDefaults.shapes(),
                                        onClick = {
                                            VibeHaptics.selection(view)
                                            scope.launch {
                                                InAppSelfUpdater.downloadAndInstall(
                                                    context = context,
                                                    downloadUrl = available.downloadUrl,
                                                    expectedVersionCode = available.versionCode.coerceAtLeast(code + 1L),
                                                    onState = { selfUpdateState = it }
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp).postPressIconBounce()
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            stringResource(
                                                when (selfUpdateState) {
                                                    is SelfUpdateState.PermissionRequired -> R.string.update_install_now
                                                    is SelfUpdateState.Downloading -> R.string.update_downloading
                                                    is SelfUpdateState.Verifying -> R.string.update_verifying_apk
                                                    else -> R.string.update_download_and_install
                                                }
                                            )
                                        )
                                    }
                                }
                                CompletePressFilledTonalButton(
                                    modifier = actionModifier,
                                    shapes = AppButtonDefaults.shapes(),
                                    onClick = {
                                        VibeHaptics.selection(view)
                                        openFailed = !openUpdatePage(context, available.page)
                                    }
                                ) { Text(stringResource(R.string.update_open_release)) }
                            }
                        }
                    }
                    CompletePressTextButton(
                        modifier = actionModifier.testTag("AboutCheckUpdateButton"),
                        enabled = !checking,
                        onClick = {
                            if (!checking) {
                                VibeHaptics.selection(view)
                                checking = true
                                openFailed = false
                                result = null
                                selfUpdateState = SelfUpdateState.Idle
                                scope.launch {
                                    try {
                                        result = checkForUpdates(code)
                                    } finally {
                                        checking = false
                                    }
                                }
                            }
                        }
                    ) {
                        AnimatedContent(
                            targetState = checking,
                            transitionSpec = {
                                if (minimalMotion) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    (fadeIn(VibeMotion.fastEffects()) + scaleIn(VibeMotion.fastSpatial(), initialScale = 0.88f))
                                        .togetherWith(fadeOut(VibeMotion.fastEffects()) + scaleOut(VibeMotion.fastSpatial(), targetScale = 0.88f))
                                }
                            },
                            label = "aboutCheckUpdateButtonContent"
                        ) { isChecking ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isChecking) {
                                    LoadingIndicator(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .testTag("AboutUpdateCheckingSpinner")
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.SystemUpdate,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp).postPressIconBounce()
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(if (isChecking) R.string.update_checking else R.string.update_check))
                            }
                        }
                    }
                }
                AppUpdateChannel.PLAY -> CompletePressTextButton(
                    modifier = actionModifier,
                    onClick = {
                        VibeHaptics.selection(view)
                        val store = Uri.parse("market://details?id=${context.packageName}")
                        val web = Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
                        openFailed = !openUpdatePage(context, store, "com.android.vending") &&
                            !openUpdatePage(context, web)
                    }
                ) { Text(stringResource(R.string.update_open_play)) }
                AppUpdateChannel.UNKNOWN -> UpdateStatus(stringResource(R.string.update_unknown_source))
            }
            if (openFailed) UpdateStatus(stringResource(R.string.update_open_failed))
        }
    }
}

@Composable
private fun UpdateStatusBanner(
    message: String,
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, iconTint.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun UpdateStatus(message: String) {
    Text(
        message,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Suppress("DEPRECATION")
private fun installedUpdateChannel(context: Context): AppUpdateChannel {
    val manager = context.packageManager
    val packageName = context.packageName
    val installer = try {
        if (Build.VERSION.SDK_INT >= 30) manager.getInstallSourceInfo(packageName).installingPackageName
        else manager.getInstallerPackageName(packageName)
    } catch (_: PackageManager.NameNotFoundException) {
        return AppUpdateChannel.UNKNOWN
    } catch (_: IllegalArgumentException) {
        return AppUpdateChannel.UNKNOWN
    }
    val githubDistribution = manager.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
        .metaData?.getBoolean("com.ricky688.vibefinance.GITHUB_DISTRIBUTION") == true
    return appUpdateChannel(installer, githubDistribution)
}

private fun openUpdatePage(context: Context, uri: Uri, handler: String? = null): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage(handler))
    true
} catch (_: ActivityNotFoundException) {
    false
}
