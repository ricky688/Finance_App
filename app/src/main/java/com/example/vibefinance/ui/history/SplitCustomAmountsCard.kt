@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vibefinance.R
import com.example.vibefinance.ui.components.AppButtonDefaults
import com.example.vibefinance.ui.components.CompletePressTextButton
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import com.example.vibefinance.util.VibeHaptics
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SplitCustomAmountsCard(
    participants: List<SplitParticipant>,
    seatGroups: List<SplitSeatGroup> = emptyList(),
    amountInputs: Map<String, String>,
    totalAmount: Double,
    isDark: Boolean,
    sliceColorFor: (Int, Boolean) -> Color,
    onAmountChange: (String, String) -> Unit,
    onUngroup: (String) -> Unit = {},
    onAssignRemainderToFriends: () -> Unit,
    onAssignRemainderToSelf: () -> Unit,
    onResetEqual: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val allocated = participants.sumOf { p ->
        amountInputs[p.id]?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
    }
    val diff = totalAmount - allocated

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth().testTag("SplitCustomAmountsCard")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.split_bill_custom_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                CompletePressTextButton(
                    onClick = {
                        VibeHaptics.lightTick(view)
                        onResetEqual()
                    },
                    shapes = AppButtonDefaults.shapes(),
                    modifier = Modifier.testTag("SplitCustomResetButton")
                ) {
                    Text(stringResource(R.string.split_bill_custom_reset_equal))
                }
            }

            val groupsToRender = seatGroups.ifEmpty {
                participants.map { p ->
                    SplitSeatGroup(
                        key = p.id,
                        groupId = null,
                        members = listOf(p),
                        isSelfGroup = p.isSelf,
                        totalShare = amountInputs[p.id]?.toDoubleOrNull() ?: 0.0
                    )
                }
            }
            groupsToRender.forEachIndexed { gIdx, seat ->
                if (!seat.isMerged) {
                    val person = seat.members.first()
                    val pIdx = participants.indexOfFirst { it.id == person.id }.coerceAtLeast(gIdx)
                    SplitCustomPersonRow(
                        person = person,
                        accent = sliceColorFor(pIdx, person.isSelf),
                        amountText = amountInputs[person.id].orEmpty(),
                        isDark = isDark,
                        showBudgetHint = person.isSelf,
                        onAmountChange = { onAmountChange(person.id, it) }
                    )
                } else {
                    val groupSum = seat.members.sumOf { m ->
                        amountInputs[m.id]?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("SplitCustomGroup_${seat.key}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MergedContactAvatarBadge(
                                    members = seat.members,
                                    accentColor = sliceColorFor(gIdx, seat.isSelfGroup),
                                    memberAccentFor = { m, _ ->
                                        val mIdx = participants.indexOfFirst { it.id == m.id }.coerceAtLeast(0)
                                        sliceColorFor(mIdx, m.isSelf)
                                    },
                                    size = 28.dp,
                                    isDark = isDark,
                                    showCountBadge = false,
                                    haloColor = MaterialTheme.colorScheme.surfaceContainer
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(
                                            R.string.split_bill_group_custom_header,
                                            seat.displayName,
                                            seat.headcount,
                                            groupSum
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (seat.isSelfGroup) {
                                        Text(
                                            text = stringResource(R.string.split_bill_custom_you_budget_hint),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                seat.groupId?.let { gid ->
                                    IconButton(
                                        onClick = {
                                            VibeHaptics.lightTick(view)
                                            onUngroup(gid)
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.split_bill_group_ungroup),
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            seat.members.forEach { person ->
                                val pIdx = participants.indexOfFirst { it.id == person.id }.coerceAtLeast(0)
                                SplitCustomPersonRow(
                                    person = person,
                                    accent = sliceColorFor(pIdx, person.isSelf),
                                    amountText = amountInputs[person.id].orEmpty(),
                                    isDark = isDark,
                                    showBudgetHint = false,
                                    onAmountChange = { onAmountChange(person.id, it) }
                                )
                            }
                        }
                    }
                }
            }

            val statusText = when {
                abs(diff) < 0.01 -> stringResource(R.string.split_bill_custom_balanced, totalAmount)
                diff > 0.0 -> stringResource(R.string.split_bill_custom_remaining, diff)
                else -> stringResource(R.string.split_bill_custom_over, abs(diff))
            }
            val statusColor = when {
                abs(diff) < 0.01 -> MaterialTheme.colorScheme.primary
                diff > 0.0 -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.error
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = statusColor,
                modifier = Modifier.testTag("SplitCustomBalanceStatus")
            )

            if (diff >= 0.01 && participants.size > 1) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            VibeHaptics.lightTick(view)
                            onAssignRemainderToFriends()
                        },
                        label = { Text(stringResource(R.string.split_bill_custom_remainder_to_friends), maxLines = 1) },
                        shape = CircleShape,
                        modifier = Modifier.testTag("SplitDistributeRemainder")
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            VibeHaptics.lightTick(view)
                            onAssignRemainderToSelf()
                        },
                        label = { Text(stringResource(R.string.split_bill_custom_remainder_to_self), maxLines = 1) },
                        shape = CircleShape,
                        modifier = Modifier.testTag("SplitAssignRemainderToSelf")
                    )
                }
            }
        }
    }
}

@Composable
private fun SplitCustomPersonRow(
    person: SplitParticipant,
    accent: Color,
    amountText: String,
    isDark: Boolean,
    showBudgetHint: Boolean,
    onAmountChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ContactAvatarBadge(
            participant = person,
            accentColor = accent,
            size = 34.dp,
            isDark = isDark
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = person.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (person.isSelf) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showBudgetHint) {
                Text(
                    text = stringResource(R.string.split_bill_custom_you_budget_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        OutlinedTextField(
            value = amountText,
            onValueChange = { next ->
                val cleaned = next.filter { it.isDigit() || it == '.' }
                if (cleaned.count { it == '.' } <= 1) {
                    onAmountChange(cleaned)
                }
            },
            prefix = { Text("HK$", style = MaterialTheme.typography.labelMedium) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .width(136.dp)
                .testTag("SplitCustomAmount_${person.id}")
        )
    }
}
