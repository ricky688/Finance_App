package com.example.vibefinance.ui.recurring

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.SubscriptionBillingChannel
import com.example.vibefinance.data.entity.SubscriptionQuickLaunch
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.common.bouncyClickable
import com.example.vibefinance.ui.home.CategoryIcon
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.util.LocalAppManager
import com.example.vibefinance.util.VibeHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun rememberInstalledAppIcon(packageName: String?): Bitmap? {
    val context = LocalContext.current
    val cleanPkg = packageName?.trim()?.takeIf { it.isNotEmpty() && !it.equals("none", ignoreCase = true) }
    return produceState<Bitmap?>(initialValue = null, key1 = context, key2 = cleanPkg) {
        value = if (cleanPkg == null) {
            null
        } else {
            withContext(Dispatchers.IO) { LocalAppManager.getAppIcon(context, cleanPkg) }
        }
    }.value
}

@Composable
internal fun SubscriptionAvatar(
    packageName: String?,
    fallbackEmoji: String? = null,
    category: String,
    shape: Shape,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    size: Dp = 44.dp,
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
    modifier: Modifier = Modifier
) {
    val appIcon = rememberInstalledAppIcon(packageName)
    val minimal = LocalExperience.current.motion == MotionLevel.MINIMAL
    val contentKey = when {
        appIcon != null -> "app:${packageName.orEmpty()}"
        !fallbackEmoji.isNullOrBlank() -> "emoji:$fallbackEmoji"
        else -> "cat:$category"
    }

    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = if (appIcon != null) Color.Transparent else containerColor,
        border = border
    ) {
        AnimatedContent(
            targetState = contentKey,
            transitionSpec = {
                if (minimal) {
                    fadeIn(snap()).togetherWith(fadeOut(snap()))
                } else {
                    (fadeIn(VibeMotion.fastEffects()) + scaleIn(VibeMotion.fastSpatial(), initialScale = 0.82f))
                        .togetherWith(fadeOut(VibeMotion.fastEffects()) + scaleOut(VibeMotion.fastSpatial(), targetScale = 0.86f))
                }
            },
            label = "subscriptionAvatarMorph"
        ) { key ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when {
                    key.startsWith("app:") && appIcon != null -> {
                        Image(
                            bitmap = appIcon.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(shape)
                        )
                    }
                    key.startsWith("emoji:") && !fallbackEmoji.isNullOrBlank() -> {
                        Text(text = fallbackEmoji, fontSize = (size.value * 0.45f).sp)
                    }
                    else -> {
                        CategoryIcon(
                            category = category,
                            tint = iconTint,
                            modifier = Modifier.size(size * 0.5f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SubscriptionBillingChannelIcon(channel: SubscriptionBillingChannel?): ImageVector = when (channel) {
    SubscriptionBillingChannel.GOOGLE_PLAY -> Icons.Rounded.Shop
    SubscriptionBillingChannel.IN_APP -> Icons.Rounded.PhoneIphone
    SubscriptionBillingChannel.DIRECT_WEB -> Icons.Rounded.Language
    SubscriptionBillingChannel.CARRIER_THIRD_PARTY -> Icons.AutoMirrored.Rounded.ReceiptLong
    SubscriptionBillingChannel.OTHER -> Icons.Rounded.MoreHoriz
    null -> Icons.Rounded.Block
}

@Composable
internal fun subscriptionBillingChannelTitle(channel: SubscriptionBillingChannel?): String = when (channel) {
    SubscriptionBillingChannel.GOOGLE_PLAY -> stringResource(R.string.sub_channel_google_play)
    SubscriptionBillingChannel.IN_APP -> stringResource(R.string.sub_channel_in_app)
    SubscriptionBillingChannel.DIRECT_WEB -> stringResource(R.string.sub_channel_direct_web)
    SubscriptionBillingChannel.CARRIER_THIRD_PARTY -> stringResource(R.string.sub_channel_carrier)
    SubscriptionBillingChannel.OTHER -> stringResource(R.string.sub_channel_other)
    null -> stringResource(R.string.sub_channel_none)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SubscriptionBillingChannelSection(
    selectedChannelName: String?,
    customText: String,
    onChannelSelected: (SubscriptionBillingChannel?) -> Unit,
    onCustomTextChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticView = LocalView.current
    val selected = SubscriptionBillingChannel.fromName(selectedChannelName)
    val minimal = LocalExperience.current.motion == MotionLevel.MINIMAL

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.sub_billing_channel_label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().testTag("SubscriptionBillingChannelRow"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val options: List<SubscriptionBillingChannel?> = listOf(null) + SubscriptionBillingChannel.entries
            options.forEach { channel ->
                val isSelected = selected == channel
                val corner by animateDpAsState(
                    targetValue = if (isSelected) 16.dp else 10.dp,
                    animationSpec = if (minimal) snap() else VibeMotion.fastSpatial(),
                    label = "billingChannelCorner"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.12f else 1f,
                    animationSpec = if (minimal) snap() else VibeMotion.fastSpatial(),
                    label = "billingChannelIconScale"
                )
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        VibeHaptics.selection(hapticView)
                        onChannelSelected(channel)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = SubscriptionBillingChannelIcon(channel),
                            contentDescription = null,
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                    },
                    label = {
                        Text(
                            text = subscriptionBillingChannelTitle(channel),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    shape = RoundedCornerShape(corner),
                    modifier = Modifier.testTag("BillingChannel_${channel?.name ?: "NONE"}")
                )
            }
        }
        AnimatedVisibility(
            visible = selected == SubscriptionBillingChannel.OTHER,
            enter = if (minimal) fadeIn(snap()) else (expandVertically(VibeMotion.defaultSpatial(), expandFrom = Alignment.Top) + fadeIn(VibeMotion.fastEffects())),
            exit = if (minimal) fadeOut(snap()) else (shrinkVertically(VibeMotion.defaultSpatial(), shrinkTowards = Alignment.Top) + fadeOut(VibeMotion.fastEffects()))
        ) {
            OutlinedTextField(
                value = customText,
                onValueChange = onCustomTextChange,
                label = { Text(stringResource(R.string.sub_channel_custom_label)) },
                placeholder = { Text(stringResource(R.string.sub_channel_custom_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .testTag("SubscriptionBillingChannelCustom")
            )
        }
    }
}

@Composable
internal fun SubscriptionAppIconEditorTrigger(
    packageName: String?,
    fallbackEmoji: String?,
    category: String,
    accentColor: Color,
    shape: Shape,
    onPickClick: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hapticView = LocalView.current
    val minimal = LocalExperience.current.motion == MotionLevel.MINIMAL
    val appLabel = remember(context, packageName) {
        packageName?.takeIf { it.isNotBlank() }?.let { LocalAppManager.getAppLabel(context, it) }
    }
    val rowBg by animateColorAsState(
        targetValue = if (!packageName.isNullOrBlank()) accentColor.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        animationSpec = if (minimal) snap() else VibeMotion.fastEffects(),
        label = "subAppIconRowBg"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = rowBg,
        border = BorderStroke(
            1.dp,
            if (!packageName.isNullOrBlank()) accentColor.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(shape = RoundedCornerShape(16.dp)) {
                VibeHaptics.lightTick(hapticView)
                onPickClick()
            }
            .testTag("SubscriptionAppIconPickerTrigger")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                SubscriptionAvatar(
                    packageName = packageName,
                    fallbackEmoji = fallbackEmoji,
                    category = category,
                    shape = shape,
                    size = 44.dp
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.size(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.sub_app_icon_title),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = appLabel ?: stringResource(R.string.sub_app_icon_pick),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!packageName.isNullOrBlank()) {
                IconButton(
                    onClick = {
                        VibeHaptics.lightTick(hapticView)
                        onClearClick()
                    },
                    modifier = Modifier.size(32.dp).testTag("SubscriptionAppIconClear")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.sub_app_icon_clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.sub_app_icon_change),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
internal fun SubscriptionQuickLaunchRow(
    packageName: String?,
    billingChannelName: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hapticView = LocalView.current
    val channel = SubscriptionBillingChannel.fromName(billingChannelName)
    val hasApp = !packageName.isNullOrBlank()
    val isPlay = channel == SubscriptionBillingChannel.GOOGLE_PLAY
    if (!hasApp && !isPlay) return

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (hasApp) {
            FilledTonalButton(
                onClick = {
                    VibeHaptics.lightTick(hapticView)
                    SubscriptionQuickLaunch.openSubscriptionApp(context, packageName)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("SubscriptionOpenAppBtn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.sub_action_open_app),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (isPlay) {
            FilledTonalButton(
                onClick = {
                    VibeHaptics.lightTick(hapticView)
                    SubscriptionQuickLaunch.openGooglePlaySubscriptions(context, packageName)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("SubscriptionManagePlayBtn")
            ) {
                Icon(Icons.Rounded.Shop, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.sub_action_manage_play),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
