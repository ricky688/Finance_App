@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.history

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GroupWork
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vibefinance.R
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.components.AppButtonDefaults
import com.example.vibefinance.ui.components.CompletePressButton
import com.example.vibefinance.ui.components.CompletePressTextButton
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import com.example.vibefinance.util.VibeHaptics
import java.math.BigDecimal
import java.math.RoundingMode

internal const val SELF_GROUP_ID = "self"
internal const val GROUP_KEY_PREFIX = "group:"

data class SplitSeatGroup(
    val key: String,
    val groupId: String?,
    val members: List<SplitParticipant>,
    val isSelfGroup: Boolean,
    val totalShare: Double
) {
    val isMerged: Boolean get() = members.size > 1
    val headcount: Int get() = members.size
    val displayName: String get() = when {
        members.isEmpty() -> ""
        members.size == 1 -> members.first().name
        members.size == 2 -> "${members[0].name} + ${members[1].name}"
        else -> "${members[0].name} + ${members[1].name} +${members.size - 2}"
    }
}

/**
 * Drops singleton friend groups (groups with fewer than 2 seated non-self members) so
 * unseating a member cleanly dissolves a 1-person leftover group back to an individual.
 * [SELF_GROUP_ID] stays valid with >= 1 non-self member because self is always seated.
 */
internal fun normalizeGroupAssignments(
    seatedIds: List<String>,
    rawGroups: Map<String, String>
): Map<String, String> {
    val seatedSet = seatedIds.toSet()
    val filtered = rawGroups.filterKeys { it != "self" && it in seatedSet }
    val counts = filtered.values.groupingBy { it }.eachCount()
    return filtered.filter { (_, gid) ->
        gid == SELF_GROUP_ID || (counts[gid] ?: 0) >= 2
    }
}

/**
 * Recomputes [SplitBreakdown.yourShare] and [SplitBreakdown.owedToYou] when participants
 * belong to [SELF_GROUP_ID] (user pays for someone else). Individual per-person shares stay
 * intact so headcount math never shrinks.
 */
internal fun applyGroupOwnership(
    breakdown: SplitBreakdown,
    participants: List<SplitParticipant>
): SplitBreakdown {
    if (participants.none { !it.isSelf && it.groupId == SELF_GROUP_ID }) return breakdown
    val selfIds = participants
        .filter { it.isSelf || it.groupId == SELF_GROUP_ID }
        .map { it.id }
        .toSet()
    var selfSum = BigDecimal.ZERO
    var owedSum = BigDecimal.ZERO
    participants.forEach { p ->
        val amt = BigDecimal.valueOf((breakdown.sharesByParticipantId[p.id] ?: 0.0).coerceAtLeast(0.0))
            .setScale(2, RoundingMode.HALF_UP)
        if (p.id in selfIds) selfSum = selfSum.add(amt) else owedSum = owedSum.add(amt)
    }
    return breakdown.copy(
        yourShare = selfSum.toDouble(),
        owedToYou = owedSum.toDouble()
    )
}

/**
 * Collapses grouped seated participants into unified [SplitSeatGroup] entries while preserving
 * exact individual headcount and summing each group's member shares.
 */
internal fun buildSplitSeatGroups(
    seatedParticipants: List<SplitParticipant>,
    breakdown: SplitBreakdown
): List<SplitSeatGroup> {
    if (seatedParticipants.isEmpty()) return emptyList()
    val selfMember = seatedParticipants.firstOrNull { it.isSelf } ?: seatedParticipants.first()
    val nonSelf = seatedParticipants.filterNot { it.id == selfMember.id }
    val selfExtras = nonSelf.filter { it.groupId == SELF_GROUP_ID }
    val selfGroupMembers = listOf(selfMember) + selfExtras

    fun sumShares(members: List<SplitParticipant>): Double =
        members.fold(BigDecimal.ZERO) { acc, m ->
            acc.add(
                BigDecimal.valueOf((breakdown.sharesByParticipantId[m.id] ?: 0.0).coerceAtLeast(0.0))
                    .setScale(2, RoundingMode.HALF_UP)
            )
        }.toDouble()

    val result = mutableListOf<SplitSeatGroup>()
    result += SplitSeatGroup(
        key = SELF_GROUP_ID,
        groupId = if (selfGroupMembers.size > 1) SELF_GROUP_ID else null,
        members = selfGroupMembers,
        isSelfGroup = true,
        totalShare = sumShares(selfGroupMembers)
    )

    val remaining = nonSelf.filter { it.groupId != SELF_GROUP_ID }
    val groupMembersById = remaining
        .filter { !it.groupId.isNullOrBlank() }
        .groupBy { it.groupId!! }
    val emittedGroups = mutableSetOf<String>()

    remaining.forEach { person ->
        val gid = person.groupId?.takeIf { it.isNotBlank() }
        val groupMembers = if (gid != null) groupMembersById[gid].orEmpty() else emptyList()
        if (gid != null && groupMembers.size >= 2) {
            if (emittedGroups.add(gid)) {
                result += SplitSeatGroup(
                    key = "$GROUP_KEY_PREFIX$gid",
                    groupId = gid,
                    members = groupMembers,
                    isSelfGroup = false,
                    totalShare = sumShares(groupMembers)
                )
            }
        } else {
            result += SplitSeatGroup(
                key = person.id,
                groupId = null,
                members = listOf(person),
                isSelfGroup = false,
                totalShare = sumShares(listOf(person))
            )
        }
    }
    return result
}

internal fun formatAaParticipantDisplayNames(
    participants: List<SplitParticipant>,
    selfLabel: String
): String {
    val visible = participants.filter { !it.id.startsWith("guest:") || !it.groupId.isNullOrBlank() }
    if (visible.isEmpty()) return ""
    val selfGrouped = visible.filter { it.groupId == SELF_GROUP_ID }
    val others = visible.filter { it.groupId != SELF_GROUP_ID }
    val friendGroups = others.filter { !it.groupId.isNullOrBlank() }.groupBy { it.groupId!! }
    val emitted = mutableSetOf<String>()
    val tokens = mutableListOf<String>()
    if (selfGrouped.isNotEmpty()) {
        tokens += "($selfLabel + ${selfGrouped.joinToString(" + ") { it.name }})"
    }
    others.forEach { p ->
        val gid = p.groupId?.takeIf { it.isNotBlank() }
        val members = if (gid != null) friendGroups[gid].orEmpty() else emptyList()
        if (gid != null && members.size >= 2) {
            if (emitted.add(gid)) {
                tokens += "(${members.joinToString(" + ") { it.name }})"
            }
        } else if (!p.id.startsWith("guest:")) {
            tokens += p.name
        }
    }
    return tokens.joinToString(", ")
}

/**
 * Renders a single contact avatar or a fused overlapping cluster when 2+ contacts are grouped
 * into one payer unit, with a crisp surface cutout halo and optional headcount badge.
 */
@Composable
internal fun MergedContactAvatarBadge(
    members: List<SplitParticipant>,
    accentColor: Color,
    memberAccentFor: (SplitParticipant, Int) -> Color = { _, _ -> accentColor },
    size: Dp,
    modifier: Modifier = Modifier,
    isDark: Boolean = MaterialTheme.colorScheme.surface.let {
        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.5f
    },
    showCountBadge: Boolean = true,
    haloColor: Color = MaterialTheme.colorScheme.surface
) {
    if (members.isEmpty()) return
    if (members.size == 1) {
        ContactAvatarBadge(
            participant = members.first(),
            accentColor = memberAccentFor(members.first(), 0),
            size = size,
            modifier = modifier,
            isDark = isDark
        )
        return
    }

    val visibleMembers = members.take(if (members.size == 3) 3 else 2)
    val extraCount = (members.size - visibleMembers.size).coerceAtLeast(0)
    val totalSlots = visibleMembers.size + if (extraCount > 0) 1 else 0
    val itemSize = if (totalSlots >= 3) size * 0.78f else size * 0.86f
    val stepX = itemSize * 0.56f
    val clusterWidth = itemSize + stepX * (totalSlots - 1)
    val haloPadding = if (size >= 34.dp) 2.dp else 1.5.dp

    Box(
        modifier = modifier
            .size(width = clusterWidth, height = size),
        contentAlignment = Alignment.CenterStart
    ) {
        visibleMembers.forEachIndexed { idx, person ->
            val xOff = stepX * idx
            Box(
                modifier = Modifier
                    .offset(x = xOff)
                    .size(itemSize + haloPadding * 2)
                    .clip(CircleShape)
                    .background(if (idx > 0) haloColor else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                ContactAvatarBadge(
                    participant = person,
                    accentColor = memberAccentFor(person, idx),
                    size = itemSize,
                    isDark = isDark
                )
            }
        }
        if (extraCount > 0) {
            val xOff = stepX * visibleMembers.size
            Box(
                modifier = Modifier
                    .offset(x = xOff)
                    .size(itemSize + haloPadding * 2)
                    .clip(CircleShape)
                    .background(haloColor),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(itemSize),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.5.dp, accentColor)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "+$extraCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = (itemSize.value * 0.34f).sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
        if (showCountBadge && size >= 32.dp) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(1.5.dp, haloColor),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${members.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
internal fun SplitMergeGroupDialog(
    participants: List<SplitParticipant>,
    initialSelectedIds: List<String> = emptyList(),
    isDark: Boolean,
    accentFor: (SplitParticipant, Int) -> Color,
    onDismiss: () -> Unit,
    onConfirmGroup: (List<String>) -> Unit
) {
    val view = LocalView.current
    val selectedIds = remember(participants, initialSelectedIds) {
        mutableStateListOf<String>().apply {
            addAll(initialSelectedIds.filter { id -> participants.any { it.id == id } })
        }
    }
    val selectedMembers = participants.filter { it.id in selectedIds }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.GroupWork,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.split_bill_group_dialog_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.split_bill_group_dialog_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Live merged icon preview
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnimatedContent(
                            targetState = selectedMembers,
                            transitionSpec = {
                                (fadeIn(VibeMotion.fastEffects()) + scaleIn(VibeMotion.defaultSpatial(), initialScale = 0.85f))
                                    .togetherWith(fadeOut(VibeMotion.fastEffects()) + scaleOut(VibeMotion.fastSpatial(), targetScale = 0.85f))
                            },
                            label = "mergePreviewAvatar"
                        ) { members ->
                            if (members.isEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.GroupWork,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            } else {
                                MergedContactAvatarBadge(
                                    members = members,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    memberAccentFor = { p, _ ->
                                        val idx = participants.indexOfFirst { it.id == p.id }.coerceAtLeast(0)
                                        accentFor(p, idx)
                                    },
                                    size = 40.dp,
                                    isDark = isDark,
                                    haloColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    selectedMembers.isEmpty() -> stringResource(R.string.split_bill_group_pick_prompt)
                                    selectedMembers.size == 1 -> selectedMembers.first().name
                                    else -> selectedMembers.joinToString(" + ") { it.name }
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (selectedMembers.size >= 2) {
                                    stringResource(R.string.split_bill_group_preview_count, selectedMembers.size)
                                } else {
                                    stringResource(R.string.split_bill_group_need_two)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selectedMembers.size >= 2) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    participants.forEachIndexed { idx, person ->
                        val checked = person.id in selectedIds
                        val accent = accentFor(person, idx)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (checked) 1.5.dp else 1.dp,
                                color = if (checked) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    VibeHaptics.selection(view)
                                    if (checked) selectedIds.remove(person.id) else selectedIds.add(person.id)
                                }
                                .testTag("SplitGroupPick_${person.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ContactAvatarBadge(
                                    participant = person,
                                    accentColor = accent,
                                    size = 34.dp,
                                    isDark = isDark
                                )
                                Text(
                                    text = person.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (checked || person.isSelf) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (checked) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            CompletePressButton(
                enabled = selectedIds.size >= 2,
                onClick = {
                    VibeHaptics.successConfirm(view)
                    onConfirmGroup(selectedIds.toList())
                },
                shapes = AppButtonDefaults.shapes(),
                modifier = Modifier.testTag("SplitGroupConfirmButton")
            ) {
                Text(stringResource(R.string.split_bill_group_confirm, selectedIds.size.coerceAtLeast(2)))
            }
        },
        dismissButton = {
            CompletePressTextButton(
                onClick = onDismiss,
                shapes = AppButtonDefaults.shapes()
            ) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}
