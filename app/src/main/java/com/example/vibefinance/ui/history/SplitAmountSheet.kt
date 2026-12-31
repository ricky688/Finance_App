@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.history

import com.example.vibefinance.ui.components.CompletePressTextButton
import com.example.vibefinance.ui.components.postPressIconBounce
import com.example.vibefinance.ui.common.horizontalFadingEdge

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupWork
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.theme.ChartColors
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.BatchTransactionResult
import com.example.vibefinance.ui.components.AppButtonDefaults
import com.example.vibefinance.ui.components.AppModalBottomSheet
import com.example.vibefinance.ui.components.CompletePressButton
import com.example.vibefinance.ui.components.CompletePressFilledTonalButton
import com.example.vibefinance.ui.components.CompletePressOutlinedButton
import com.example.vibefinance.ui.components.RollingNumberText
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import com.example.vibefinance.util.CoordinatedPreferences
import com.example.vibefinance.util.VibeHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class SplitParticipant(
    val id: String,
    val name: String,
    val photoPath: String? = null,
    val isSelf: Boolean = false,
    val presetIcon: String? = null,
    val colorIndex: Int? = null,
    val customAmount: Double? = null,
    val groupId: String? = null
)

data class SplitBreakdown(
    val totalAmount: Double,
    val yourShare: Double,
    val owedToYou: Double,
    val sharesByParticipantId: Map<String, Double>
)

private const val GUEST_PREFIX = "guest:"

/**
 * Splits [baseAmount] + [tipPercent]% cleanly in whole cents, distributing any remaining odd cents
 * 1 cent at a time across the first seated participants so shares always sum to the exact total.
 */
fun calculateExactSplitShares(
    baseAmount: Double,
    tipPercent: Int,
    participantIds: List<String>
): SplitBreakdown {
    if (!baseAmount.isFinite() || baseAmount <= 0.0 || participantIds.isEmpty()) {
        return SplitBreakdown(0.0, 0.0, 0.0, emptyMap())
    }
    val totalCents = BigDecimal.valueOf(baseAmount)
        .multiply(BigDecimal(100 + tipPercent.coerceAtLeast(0)))
        .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        .movePointRight(2)
        .toLong()
        .coerceAtLeast(0L)
    val totalAmount = BigDecimal.valueOf(totalCents, 2).toDouble()
    val count = participantIds.size
    val baseCents = totalCents / count
    val remainder = (totalCents % count).toInt()
    val shares = linkedMapOf<String, Double>()
    var yourCents = 0L
    participantIds.forEachIndexed { index, id ->
        val personCents = baseCents + if (index < remainder) 1L else 0L
        if (index == 0) yourCents = personCents
        shares[id] = BigDecimal.valueOf(personCents, 2).toDouble()
    }
    val owedCents = (totalCents - yourCents).coerceAtLeast(0L)
    return SplitBreakdown(
        totalAmount = totalAmount,
        yourShare = BigDecimal.valueOf(yourCents, 2).toDouble(),
        owedToYou = BigDecimal.valueOf(owedCents, 2).toDouble(),
        sharesByParticipantId = shares
    )
}

/**
 * Suggests real-world rounded-up collection amounts (for example HK$197 -> HK$200, or HK$591 -> HK$600)
 * so users can record slightly overpaid AA cash/FPS returns in a single tap.
 */
internal fun suggestRoundUpTargets(expectedAmount: Double): List<Double> {
    if (!expectedAmount.isFinite() || expectedAmount <= 0.0) return emptyList()
    val steps = if (expectedAmount >= 100.0) listOf(5.0, 10.0, 50.0, 100.0)
    else listOf(1.0, 5.0, 10.0, 20.0)

    val out = linkedSetOf<Double>()
    for (step in steps) {
        val candidate = ceil(expectedAmount / step) * step
        if (candidate - expectedAmount >= 0.01 && candidate - expectedAmount <= maxOf(50.0, expectedAmount * 0.25)) {
            out.add(BigDecimal.valueOf(candidate).setScale(2, RoundingMode.HALF_UP).toDouble())
        }
        if (out.size >= 2) break
    }
    return out.toList()
}

/**
 * Computes a custom-amount split where each participant pays a user-specified amount.
 * [owedToYou] sums all non-self participants' custom amounts (or falls back to total - yourShare
 * when no friend custom amounts were entered).
 */
fun calculateCustomSplitShares(
    baseAmount: Double,
    tipPercent: Int,
    participantIds: List<String>,
    customAmounts: Map<String, Double>
): SplitBreakdown {
    if (!baseAmount.isFinite() || baseAmount <= 0.0 || participantIds.isEmpty()) {
        return SplitBreakdown(0.0, 0.0, 0.0, emptyMap())
    }
    val totalCents = BigDecimal.valueOf(baseAmount)
        .multiply(BigDecimal(100 + tipPercent.coerceAtLeast(0)))
        .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        .movePointRight(2)
        .toLong()
        .coerceAtLeast(0L)
    val totalAmount = BigDecimal.valueOf(totalCents, 2).toDouble()
    val shares = linkedMapOf<String, Double>()
    participantIds.forEach { id ->
        val raw = customAmounts[id]?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        shares[id] = BigDecimal.valueOf(raw).setScale(2, RoundingMode.HALF_UP).toDouble()
    }
    val selfId = participantIds.first()
    val yourShare = (shares[selfId] ?: 0.0).coerceAtLeast(0.0)
    val friendsSum = shares.filterKeys { it != selfId }.values.sum()
    val owedToYou = BigDecimal.valueOf(friendsSum.coerceAtLeast(0.0))
        .setScale(2, RoundingMode.HALF_UP)
        .toDouble()
    return SplitBreakdown(
        totalAmount = totalAmount,
        yourShare = yourShare,
        owedToYou = owedToYou,
        sharesByParticipantId = shares
    )
}

/**
 * Computes the expected AA split breakdown for a transaction that was marked as AA beforehand.
 * Respects custom user share ([TransactionEntity.aaUserShare]) and saved per-friend custom amounts.
 */
internal fun calculateSavedAaBreakdown(transaction: TransactionEntity): SplitBreakdown? {
    val count = transaction.aaSplitCount?.takeIf { it in 2..20 } ?: return null
    val base = abs(transaction.amount)
    val decoded = decodeAaParticipants(transaction.aaParticipantNames)
    val hasFriendCustom = decoded.any { it.customAmount != null }
    val hasSelfGroup = decoded.any { it.groupId == SELF_GROUP_ID }
    val hasCustom = hasFriendCustom || (transaction.aaUserShare != null && !hasSelfGroup)
    if (!hasCustom) {
        val friendSlots = (count - 1).coerceAtLeast(1)
        val friendParticipants = buildList {
            decoded.take(friendSlots).forEach { add(it) }
            var g = 1
            while (size < friendSlots) {
                val gid = "$GUEST_PREFIX$g"
                if (none { it.id == gid }) add(SplitParticipant(id = gid, name = gid))
                g++
            }
        }
        val all = listOf(SplitParticipant(id = "self", name = "self", isSelf = true)) + friendParticipants
        val equal = calculateExactSplitShares(base, transaction.aaTipPercent, all.map { it.id })
        return applyGroupOwnership(equal, all)
    }
    val totalAmount = BigDecimal.valueOf(base)
        .multiply(BigDecimal(100 + transaction.aaTipPercent.coerceAtLeast(0)))
        .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        .toDouble()
    val savedGroupUserShare = transaction.aaUserShare?.takeIf { it.isFinite() && it >= 0.0 }
        ?.coerceIn(0.0, totalAmount)
        ?: transaction.effectiveAaUserShare().coerceIn(0.0, totalAmount)
    val friendSlots = (count - 1).coerceAtLeast(1)
    val friendIds = buildList {
        decoded.take(friendSlots).forEach { add(it.id) }
        var g = 1
        while (size < friendSlots) {
            val gid = "$GUEST_PREFIX$g"
            if (gid !in this) add(gid)
            g++
        }
    }
    val decodedById = decoded.associateBy { it.id }
    val selfGroupedCustomSum = friendIds.sumOf { fid ->
        val p = decodedById[fid]
        if (p?.groupId == SELF_GROUP_ID) p.customAmount?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0 else 0.0
    }
    val individualSelfShare = if (hasSelfGroup && hasFriendCustom) {
        (savedGroupUserShare - selfGroupedCustomSum).coerceAtLeast(0.0)
    } else {
        savedGroupUserShare
    }
    val shares = linkedMapOf<String, Double>(
        "self" to BigDecimal.valueOf(individualSelfShare).setScale(2, RoundingMode.HALF_UP).toDouble()
    )
    var assignedNonSelf = 0.0
    val unassigned = mutableListOf<String>()
    friendIds.forEach { fid ->
        val custom = decodedById[fid]?.customAmount?.takeIf { it.isFinite() && it >= 0.0 }
        if (custom != null) {
            val rounded = BigDecimal.valueOf(custom).setScale(2, RoundingMode.HALF_UP).toDouble()
            shares[fid] = rounded
            assignedNonSelf += rounded
        } else {
            unassigned += fid
        }
    }
    val remainingForUnassigned = (totalAmount - individualSelfShare - assignedNonSelf).coerceAtLeast(0.0)
    if (unassigned.isNotEmpty()) {
        val remCents = BigDecimal.valueOf(remainingForUnassigned).setScale(2, RoundingMode.HALF_UP).movePointRight(2).toLong()
        val each = remCents / unassigned.size
        val extra = (remCents % unassigned.size).toInt()
        unassigned.forEachIndexed { idx, fid ->
            val amt = BigDecimal.valueOf(each + if (idx < extra) 1L else 0L, 2).toDouble()
            shares[fid] = amt
            assignedNonSelf += amt
        }
    }
    val allForOwnership = listOf(SplitParticipant(id = "self", name = "self", isSelf = true)) +
        friendIds.map { fid -> decodedById[fid] ?: SplitParticipant(id = fid, name = fid) }
    val owedSum = friendIds
        .filter { fid -> decodedById[fid]?.groupId != SELF_GROUP_ID }
        .sumOf { shares[it] ?: 0.0 }
    val baseBreakdown = SplitBreakdown(
        totalAmount = totalAmount,
        yourShare = BigDecimal.valueOf(savedGroupUserShare).setScale(2, RoundingMode.HALF_UP).toDouble(),
        owedToYou = BigDecimal.valueOf(
            if (hasFriendCustom || hasSelfGroup) owedSum else (totalAmount - savedGroupUserShare).coerceAtLeast(0.0)
        ).setScale(2, RoundingMode.HALF_UP).toDouble(),
        sharesByParticipantId = shares
    )
    return if (hasSelfGroup) applyGroupOwnership(baseBreakdown, allForOwnership) else baseBreakdown
}

internal fun encodeAaParticipants(
    participants: List<SplitParticipant>,
    customAmounts: Map<String, Double>? = null
): String? {
    val others = participants.filter { p ->
        !p.isSelf && (
            !p.id.startsWith(GUEST_PREFIX) ||
                customAmounts?.get(p.id) != null ||
                p.customAmount != null ||
                !p.groupId.isNullOrBlank()
            )
    }
    if (others.isEmpty()) return null
    val arr = JSONArray()
    others.forEach { p ->
        arr.put(JSONObject().apply {
            put("id", p.id)
            put("name", p.name)
            p.presetIcon?.takeIf { it.isNotBlank() }?.let { put("presetIcon", it) }
            p.colorIndex?.let { put("colorIndex", it) }
            val amt = customAmounts?.get(p.id) ?: p.customAmount
            amt?.takeIf { it.isFinite() && it >= 0.0 }?.let {
                put("customAmount", BigDecimal.valueOf(it).setScale(2, RoundingMode.HALF_UP).toDouble())
            }
            p.groupId?.takeIf { it.isNotBlank() }?.let { put("groupId", it) }
        })
    }
    return arr.toString()
}

internal fun decodeAaParticipants(raw: String?): List<SplitParticipant> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = obj.optString("id").takeIf { it.isNotBlank() && it != "self" } ?: return@mapNotNull null
            val name = obj.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val presetIcon = obj.optString("presetIcon").takeIf { it.isNotBlank() && !obj.isNull("presetIcon") }
            val colorIndex = if (obj.has("colorIndex") && !obj.isNull("colorIndex")) obj.optInt("colorIndex") else null
            val customAmount = if (obj.has("customAmount") && !obj.isNull("customAmount")) {
                obj.optDouble("customAmount", Double.NaN).takeIf { it.isFinite() && it >= 0.0 }
            } else null
            val groupId = obj.optString("groupId").takeIf { it.isNotBlank() && !obj.isNull("groupId") }
            SplitParticipant(
                id = id,
                name = name,
                isSelf = false,
                presetIcon = presetIcon,
                colorIndex = colorIndex,
                customAmount = customAmount,
                groupId = groupId
            )
        }
    }.getOrDefault(emptyList())
}

private const val SPLIT_BENCH_PREFS = "split_amount_bench"
private const val SPLIT_BENCH_KEY = "participants_v1"
private const val SPLIT_CONTACTS_ASKED_KEY = "asked_contacts_permission_once"

private fun loadSavedBench(context: Context): List<SplitParticipant> {
    val prefs = CoordinatedPreferences.get(context, SPLIT_BENCH_PREFS)
    val raw = prefs.getString(SPLIT_BENCH_KEY, "[]").orEmpty()
    return runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            val id = obj.optString("id")
            val name = obj.optString("name")
            if (id.isBlank() || name.isBlank() || id.startsWith(GUEST_PREFIX)) return@mapNotNull null
            val photoPath = obj.optString("photoPath").takeIf { it.isNotBlank() && File(it).exists() }
            val presetIcon = obj.optString("presetIcon").takeIf { it.isNotBlank() && !obj.isNull("presetIcon") }
            val colorIndex = if (obj.has("colorIndex") && !obj.isNull("colorIndex")) obj.optInt("colorIndex") else null
            SplitParticipant(
                id = id,
                name = name,
                photoPath = photoPath,
                isSelf = false,
                presetIcon = presetIcon,
                colorIndex = colorIndex
            )
        }
    }.getOrDefault(emptyList())
}

private fun saveBench(context: Context, participants: List<SplitParticipant>) {
    val array = JSONArray()
    participants.filterNot { it.isSelf || it.id.startsWith(GUEST_PREFIX) }.take(24).forEach { p ->
        array.put(JSONObject().apply {
            put("id", p.id)
            put("name", p.name)
            put("photoPath", p.photoPath.orEmpty())
            p.presetIcon?.takeIf { it.isNotBlank() }?.let { put("presetIcon", it) }
            p.colorIndex?.let { put("colorIndex", it) }
        })
    }
    CoordinatedPreferences.get(context, SPLIT_BENCH_PREFS)
        .edit()
        .putString(SPLIT_BENCH_KEY, array.toString())
        .apply()
}

@Composable
internal fun ContactAvatarBadge(
    participant: SplitParticipant,
    accentColor: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    isDark: Boolean = MaterialTheme.colorScheme.surface.let {
        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.5f
    }
) {
    val resolvedAccent = if (participant.isSelf) MaterialTheme.colorScheme.primary
        else resolveParticipantColor(participant, accentColor, isDark)
    val bitmap = remember(participant.photoPath) {
        participant.photoPath?.let { path ->
            runCatching {
                val file = File(path)
                if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
            }.getOrNull()
        }
    }
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = if (participant.isSelf) MaterialTheme.colorScheme.primary else resolvedAccent.copy(alpha = 0.20f),
        border = BorderStroke(
            width = 2.dp,
            color = resolvedAccent
        )
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = participant.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            } else if (!participant.presetIcon.isNullOrBlank()) {
                Text(
                    text = participant.presetIcon,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = (size.value * 0.46f).sp),
                    color = Color.Unspecified
                )
            } else {
                val initial = participant.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = (size.value * 0.42f).sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (participant.isSelf) MaterialTheme.colorScheme.onPrimary else resolvedAccent
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SplitAmountSheet(
    transaction: TransactionEntity,
    onDismiss: () -> Unit,
    accounts: List<AccountEntity> = emptyList(),
    linkedReimbursements: List<TransactionEntity> = emptyList(),
    reimbursementResult: BatchTransactionResult? = null,
    onRecordReimbursement: ((requestId: String, amount: Double, accountId: Long, description: String) -> Unit)? = null,
    onSaveAaPlan: ((splitCount: Int?, tipPercent: Int, participantNamesJson: String?, customUserShare: Double?) -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.surface.let {
        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.5f
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selfName = stringResource(R.string.split_bill_you)
    val selfParticipant = remember(selfName) {
        SplitParticipant(id = "self", name = selfName, isSelf = true)
    }

    val benchParticipants = remember {
        mutableStateListOf<SplitParticipant>().apply {
            addAll(loadSavedBench(context))
        }
    }
    val savedNamedParticipants = remember(transaction.id, transaction.aaParticipantNames) {
        decodeAaParticipants(transaction.aaParticipantNames)
    }
    val seatedIds = remember(transaction.id, transaction.aaSplitCount, transaction.aaParticipantNames) {
        mutableStateListOf<String>().apply {
            add("self")
            val targetCount = transaction.aaSplitCount?.takeIf { it in 2..20 } ?: 1
            savedNamedParticipants.take(targetCount - 1).forEach { p ->
                if (p.id !in this) add(p.id)
            }
            var guestIdx = 1
            while (size < targetCount) {
                val gid = "$GUEST_PREFIX$guestIdx"
                if (gid !in this) add(gid)
                guestIdx++
            }
        }
    }
    var tipPercent by remember(transaction.id, transaction.aaTipPercent) {
        mutableIntStateOf(transaction.aaTipPercent.coerceIn(0, 100))
    }
    var showAddNameDialog by remember { mutableStateOf(false) }
    var editingBenchParticipant by remember { mutableStateOf<SplitParticipant?>(null) }
    var showCustomPeopleDialog by remember { mutableStateOf(false) }
    var customPeopleInput by remember { mutableStateOf("") }

    fun guestParticipant(guestIndex: Int): SplitParticipant = SplitParticipant(
        id = "$GUEST_PREFIX$guestIndex",
        name = context.getString(R.string.split_bill_guest_label, guestIndex),
        isSelf = false
    )

    fun setDirectPeopleCount(targetCount: Int) {
        val clamped = targetCount.coerceIn(1, 20)
        if (clamped < seatedIds.size) {
            // Remove guest placeholders from the end first before trimming named contacts
            while (seatedIds.size > clamped) {
                val guestIdx = seatedIds.indexOfLast { it.startsWith(GUEST_PREFIX) }
                if (guestIdx > 0) seatedIds.removeAt(guestIdx)
                else if (seatedIds.size > 1) seatedIds.removeAt(seatedIds.lastIndex)
                else break
            }
        } else if (clamped > seatedIds.size) {
            var nextGuest = 1
            while (seatedIds.size < clamped) {
                val candidateId = "$GUEST_PREFIX$nextGuest"
                if (candidateId !in seatedIds) seatedIds.add(candidateId)
                nextGuest++
            }
        }
    }

    val contactErrorMsg = stringResource(R.string.split_bill_pick_contact_error)
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val picked = resolvePickedContact(context, uri)
                if (picked != null) {
                    VibeHaptics.successConfirm(view)
                    val existingIdx = benchParticipants.indexOfFirst { it.id == picked.id }
                    val merged = if (existingIdx >= 0) {
                        val prev = benchParticipants[existingIdx]
                        picked.copy(
                            photoPath = picked.photoPath ?: prev.photoPath,
                            presetIcon = if (picked.photoPath != null) null else prev.presetIcon,
                            colorIndex = prev.colorIndex ?: picked.colorIndex
                        )
                    } else {
                        picked
                    }
                    if (existingIdx >= 0) {
                        benchParticipants[existingIdx] = merged
                    } else {
                        benchParticipants.add(0, merged)
                    }
                    saveBench(context, benchParticipants)
                    if (merged.id !in seatedIds) {
                        // Replace a generic guest placeholder if present so chosen total count stays intact
                        val firstGuestIdx = seatedIds.indexOfFirst { it.startsWith(GUEST_PREFIX) }
                        if (firstGuestIdx > 0) seatedIds[firstGuestIdx] = merged.id
                        else seatedIds.add(merged.id)
                    }
                } else {
                    Toast.makeText(context, contactErrorMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        contactPickerLauncher.launch(null)
    }

    fun launchContactPickerWithFirstTimePermission() {
        val prefs = CoordinatedPreferences.get(context, SPLIT_BENCH_PREFS)
        val askedOnce = prefs.getBoolean(SPLIT_CONTACTS_ASKED_KEY, false)
        if (!hasReadContactsPermission(context) && !askedOnce) {
            prefs.edit().putBoolean(SPLIT_CONTACTS_ASKED_KEY, true).apply()
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        } else {
            contactPickerLauncher.launch(null)
        }
    }

    val allParticipantsById = remember(selfParticipant, savedNamedParticipants, benchParticipants.toList(), seatedIds.toList()) {
        buildMap {
            put(selfParticipant.id, selfParticipant)
            savedNamedParticipants.forEach { put(it.id, it) }
            benchParticipants.forEach { put(it.id, it) }
            seatedIds.filter { it.startsWith(GUEST_PREFIX) }.forEach { gid ->
                val num = gid.removePrefix(GUEST_PREFIX).toIntOrNull() ?: 1
                put(gid, guestParticipant(num))
            }
        }
    }
    val participantGroups = remember(transaction.id, transaction.aaParticipantNames) {
        androidx.compose.runtime.mutableStateMapOf<String, String>().apply {
            savedNamedParticipants.forEach { p ->
                p.groupId?.takeIf { it.isNotBlank() }?.let { put(p.id, it) }
            }
        }
    }
    var showMergeGroupDialog by remember { mutableStateOf(false) }
    var mergeDialogInitialIds by remember { mutableStateOf<List<String>>(emptyList()) }
    val normalizedGroups = remember(seatedIds.toList(), participantGroups.toMap()) {
        normalizeGroupAssignments(seatedIds.toList(), participantGroups.toMap())
    }
    val hasSelfGroup = normalizedGroups.values.any { it == SELF_GROUP_ID }
    val seatedParticipants = seatedIds.mapNotNull { id ->
        val p = allParticipantsById[id] ?: return@mapNotNull null
        val gid = if (p.isSelf) {
            if (hasSelfGroup) SELF_GROUP_ID else null
        } else {
            normalizedGroups[id]
        }
        if (p.groupId == gid) p else p.copy(groupId = gid)
    }
    val baseAmount = abs(transaction.amount)
    val initialSavedBreakdown = remember(transaction.id, transaction.aaUserShare, transaction.aaParticipantNames, transaction.aaSplitCount, transaction.aaTipPercent) {
        calculateSavedAaBreakdown(transaction)
    }
    var isCustomSplitMode by remember(transaction.id, transaction.aaUserShare, transaction.aaParticipantNames) {
        val savedHasFriendCustom = savedNamedParticipants.any { it.customAmount != null }
        val savedHasSelfGroup = savedNamedParticipants.any { it.groupId == SELF_GROUP_ID }
        mutableStateOf(savedHasFriendCustom || (transaction.aaUserShare != null && !savedHasSelfGroup))
    }
    val customAmountInputs = remember(transaction.id, transaction.aaUserShare, transaction.aaParticipantNames) {
        androidx.compose.runtime.mutableStateMapOf<String, String>().apply {
            if (isCustomSplitMode && initialSavedBreakdown != null) {
                initialSavedBreakdown.sharesByParticipantId.forEach { (id, amt) ->
                    put(id, String.format(Locale.US, "%.2f", amt))
                }
            }
        }
    }
    val equalBreakdown = remember(baseAmount, tipPercent, seatedIds.toList()) {
        calculateExactSplitShares(baseAmount, tipPercent, seatedParticipants.map { it.id })
    }
    fun seedCustomInputsFromEqual() {
        customAmountInputs.clear()
        equalBreakdown.sharesByParticipantId.forEach { (id, amt) ->
            customAmountInputs[id] = String.format(Locale.US, "%.2f", amt)
        }
    }
    LaunchedEffect(isCustomSplitMode, seatedIds.toList()) {
        if (isCustomSplitMode) {
            if (customAmountInputs.isEmpty()) {
                seedCustomInputsFromEqual()
            } else {
                seatedIds.forEach { id ->
                    if (id !in customAmountInputs) {
                        val fallback = equalBreakdown.sharesByParticipantId[id] ?: 0.0
                        customAmountInputs[id] = String.format(Locale.US, "%.2f", fallback)
                    }
                }
            }
        }
    }
    val parsedCustomAmounts = remember(customAmountInputs.toMap(), seatedIds.toList()) {
        seatedIds.associateWith { id ->
            customAmountInputs[id]?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        }
    }
    val breakdown = remember(isCustomSplitMode, equalBreakdown, baseAmount, tipPercent, seatedParticipants, parsedCustomAmounts) {
        val raw = if (isCustomSplitMode && seatedParticipants.size > 1) {
            calculateCustomSplitShares(baseAmount, tipPercent, seatedParticipants.map { it.id }, parsedCustomAmounts)
        } else {
            equalBreakdown
        }
        applyGroupOwnership(raw, seatedParticipants)
    }
    val seatGroups = remember(seatedParticipants, breakdown) {
        buildSplitSeatGroups(seatedParticipants, breakdown)
    }
    val collectibleGroups = remember(seatGroups) {
        seatGroups.filterNot { it.isSelfGroup }
    }

    val alreadyRecoveredTotal = remember(linkedReimbursements) {
        linkedReimbursements.fold(BigDecimal.ZERO) { sum, tx ->
            sum.add(BigDecimal.valueOf(abs(tx.amount)).setScale(2, RoundingMode.HALF_UP))
        }.toDouble()
    }

    // Money Back collection state integrated right into AA
    var selectedPayerId by remember(transaction.id) { mutableStateOf<String?>(null) } // null = remaining / all
    val eligibleAccounts = remember(accounts) {
        accounts.filter { it.type != AccountType.INVESTMENT }
    }
    var selectedAccountId by remember(transaction.id, accounts) {
        mutableStateOf(
            // Prefer the non-CC cash/bank/wallet account or the expense account so repayments land cleanly
            eligibleAccounts.firstOrNull { it.id == transaction.accountId && it.type != AccountType.CC }?.id
                ?: eligibleAccounts.firstOrNull { it.type != AccountType.CC }?.id
                ?: eligibleAccounts.firstOrNull()?.id
                ?: transaction.accountId
        )
    }

    val remainingCollect = (breakdown.owedToYou - alreadyRecoveredTotal).coerceAtLeast(0.0)
    val selectedExpectedAmount = remember(selectedPayerId, collectibleGroups, breakdown, remainingCollect) {
        val pid = selectedPayerId
        if (pid != null) {
            collectibleGroups.firstOrNull { it.key == pid }?.totalShare
                ?: breakdown.sharesByParticipantId[pid]
                ?: remainingCollect
        } else remainingCollect
    }
    LaunchedEffect(collectibleGroups) {
        if (selectedPayerId != null && collectibleGroups.none { it.key == selectedPayerId }) {
            selectedPayerId = null
        }
    }

    var collectedInputText by remember(transaction.id) {
        mutableStateOf("")
    }
    LaunchedEffect(selectedPayerId, selectedExpectedAmount, seatedIds.toList(), tipPercent) {
        if (seatedParticipants.size > 1) {
            collectedInputText = if (selectedExpectedAmount > 0.0) {
                String.format(Locale.US, "%.2f", selectedExpectedAmount)
            } else ""
        }
    }

    var activeReimbursementRequestId by remember(transaction.id) { mutableStateOf<String?>(null) }
    var submissionError by remember(transaction.id) { mutableStateOf<String?>(null) }
    val activeOp = reimbursementResult?.takeIf { it.requestId == activeReimbursementRequestId }
    val isSubmitting = activeOp?.processing == true

    LaunchedEffect(activeOp) {
        if (activeOp != null && !activeOp.processing) {
            if (activeOp.success) {
                activeReimbursementRequestId = null
                submissionError = null
                VibeHaptics.successConfirm(view)
                Toast.makeText(context, context.getString(R.string.split_bill_recorded), Toast.LENGTH_SHORT).show()
                // Reset target back to remaining balance if more friends still owe money
                selectedPayerId = null
            } else if (!activeOp.error.isNullOrBlank()) {
                submissionError = activeOp.error
                activeReimbursementRequestId = null
            }
        }
    }

    val slicePalette = remember(isDark) {
        ChartColors.getFallbackPalette(isDark)
    }
    val primaryColor = MaterialTheme.colorScheme.primary

    fun sliceColorFor(index: Int, isSelf: Boolean): Color =
        if (isSelf) primaryColor else slicePalette[(index - 1).mod(slicePalette.size)]

    fun participantAccent(person: SplitParticipant, index: Int): Color =
        if (person.isSelf) primaryColor else resolveParticipantColor(person, sliceColorFor(index, false), isDark)

    fun ungroupById(groupId: String) {
        val toRemove = participantGroups.filterValues { it == groupId }.keys.toList()
        toRemove.forEach { participantGroups.remove(it) }
    }

    if (showMergeGroupDialog) {
        SplitMergeGroupDialog(
            participants = seatedParticipants,
            initialSelectedIds = mergeDialogInitialIds,
            isDark = isDark,
            accentFor = ::participantAccent,
            onDismiss = {
                showMergeGroupDialog = false
                mergeDialogInitialIds = emptyList()
            },
            onConfirmGroup = { pickedIds ->
                val includesSelf = "self" in pickedIds
                val targetGroupId = if (includesSelf) SELF_GROUP_ID else "grp_${UUID.randomUUID().toString().take(8)}"
                pickedIds.filter { it != "self" }.forEach { memberId ->
                    participantGroups[memberId] = targetGroupId
                }
                // Dissolve any leftover singleton group automatically
                val cleaned = normalizeGroupAssignments(seatedIds.toList(), participantGroups.toMap())
                participantGroups.clear()
                participantGroups.putAll(cleaned)
                showMergeGroupDialog = false
                mergeDialogInitialIds = emptyList()
            }
        )
    }

    if (showAddNameDialog || editingBenchParticipant != null) {
        val editing = editingBenchParticipant
        SplitParticipantAvatarDialog(
            initialParticipant = editing,
            isDark = isDark,
            onDismiss = {
                showAddNameDialog = false
                editingBenchParticipant = null
            },
            onSave = { saved ->
                val existingIdx = benchParticipants.indexOfFirst { it.id == saved.id }
                if (existingIdx >= 0) {
                    benchParticipants[existingIdx] = saved
                } else {
                    benchParticipants.add(0, saved)
                    if (saved.id !in seatedIds) {
                        val firstGuestIdx = seatedIds.indexOfFirst { it.startsWith(GUEST_PREFIX) }
                        if (firstGuestIdx > 0) seatedIds[firstGuestIdx] = saved.id
                        else seatedIds.add(saved.id)
                    }
                }
                saveBench(context, benchParticipants)
                showAddNameDialog = false
                editingBenchParticipant = null
            },
            onRemove = if (editing != null) { target ->
                benchParticipants.removeAll { it.id == target.id }
                seatedIds.removeAll { it == target.id }
                saveBench(context, benchParticipants)
                editingBenchParticipant = null
            } else null
        )
    }

    if (showCustomPeopleDialog) {
        AlertDialog(
            onDismissRequest = { showCustomPeopleDialog = false },
            title = { Text(stringResource(R.string.split_bill_people_count_title)) },
            text = {
                OutlinedTextField(
                    value = customPeopleInput,
                    onValueChange = { next -> customPeopleInput = next.filter { it.isDigit() }.take(2) },
                    placeholder = { Text("4") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("SplitCustomPeopleField")
                )
            },
            confirmButton = {
                CompletePressButton(
                    onClick = {
                        val parsed = customPeopleInput.toIntOrNull()?.coerceIn(1, 20)
                        if (parsed != null) {
                            VibeHaptics.selection(view)
                            setDirectPeopleCount(parsed)
                        }
                        showCustomPeopleDialog = false
                    },
                    shapes = AppButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.btn_confirm))
                }
            },
            dismissButton = {
                CompletePressTextButton(
                    onClick = { showCustomPeopleDialog = false },
                    shapes = AppButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    AppModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("SplitAmountSheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with bill name and total
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.split_bill_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = transaction.description.ifBlank {
                            com.example.vibefinance.ui.home.getCategoryDisplayName(transaction.category)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.split_bill_total),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    RollingNumberText(
                        text = String.format(Locale.US, "HK$%,.2f", breakdown.totalAmount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Direct People Count Selector (1-tap quick AA headcount!)
            val currentCount = seatedParticipants.size.coerceAtLeast(1)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.split_bill_people_count_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (currentCount > 1) {
                                    VibeHaptics.lightTick(view)
                                    setDirectPeopleCount(currentCount - 1)
                                }
                            },
                            enabled = currentCount > 1,
                            modifier = Modifier.size(30.dp).testTag("SplitPeopleMinus")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    customPeopleInput = currentCount.toString()
                                    showCustomPeopleDialog = true
                                }
                                .testTag("SplitPeopleBadge")
                        ) {
                            Text(
                                text = stringResource(R.string.split_bill_people_chip, currentCount),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (currentCount < 20) {
                                    VibeHaptics.lightTick(view)
                                    setDirectPeopleCount(currentCount + 1)
                                }
                            },
                            enabled = currentCount < 20,
                            modifier = Modifier.size(30.dp).testTag("SplitPeoplePlus")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                val peopleCountScroll = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalFadingEdge(peopleCountScroll, 16.dp)
                        .horizontalScroll(peopleCountScroll),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(2, 3, 4, 5, 6, 8).forEach { targetN ->
                        val selected = currentCount == targetN
                        FilterChip(
                            selected = selected,
                            onClick = {
                                VibeHaptics.selection(view)
                                setDirectPeopleCount(targetN)
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.split_bill_people_chip, targetN),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("SplitPeopleCount_$targetN")
                        )
                    }
                }

                if (currentCount > 1) {
                    val splitModes = listOf(false, true)
                    com.example.vibefinance.ui.components.ExpressiveConnectedButtonGroup(
                        items = splitModes,
                        selectedIndex = if (isCustomSplitMode) 1 else 0,
                        onItemSelected = { idx ->
                            val nextCustom = splitModes[idx]
                            if (nextCustom && !isCustomSplitMode) {
                                seedCustomInputsFromEqual()
                            }
                            isCustomSplitMode = nextCustom
                        },
                        compact = true,
                        itemModifierProvider = { idx ->
                            Modifier.testTag(if (idx == 0) "SplitModeEqualChip" else "SplitModeCustomChip")
                        },
                        labelProvider = { custom ->
                            stringResource(
                                if (custom) R.string.split_bill_mode_custom else R.string.split_bill_mode_equal
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Remold UI Circular Table with animated proportional arc slices & merged group avatars
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(262.dp),
                contentAlignment = Alignment.Center
            ) {
                val density = LocalDensity.current
                val tableDiameter = minOf(maxWidth - 96.dp, 168.dp).coerceAtLeast(132.dp)
                val avatarSize = 44.dp
                val orbitRadiusDp = tableDiameter / 2f + 35.dp
                val totalHeadcount = seatedParticipants.size.coerceAtLeast(1)
                val visualSeatCount = seatGroups.size.coerceAtLeast(1)
                val gapDeg = if (visualSeatCount > 1) 5f else 0f
                val totalShareSum = seatGroups.sumOf { it.totalShare }
                val usableDeg = (360f - gapDeg * visualSeatCount).coerceAtLeast(36f)
                val rawWeights = seatGroups.map { seat ->
                    if (!isCustomSplitMode || totalShareSum <= 0.0) seat.headcount.toFloat() / totalHeadcount
                    else (seat.totalShare / totalShareSum).toFloat().coerceAtLeast(0.04f)
                }
                val weightSum = rawWeights.sum().coerceAtLeast(0.001f)
                val animatedSweeps = rawWeights.mapIndexed { idx, w ->
                    animateFloatAsState(
                        targetValue = (usableDeg * (w / weightSum)).coerceAtLeast(6f),
                        animationSpec = VibeMotion.defaultSpatial(),
                        label = "tableSliceSweep_$idx"
                    ).value
                }
                val firstSweep = animatedSweeps.firstOrNull() ?: 360f
                val seatMidAngles = buildList {
                    var cursor = -90f - (firstSweep / 2f) - (gapDeg / 2f)
                    animatedSweeps.forEach { sweep ->
                        val start = cursor + (gapDeg / 2f)
                        add(start + sweep / 2f)
                        cursor += sweep + gapDeg
                    }
                }

                // Table ring slices (proportional to member headcount in Equal mode, share in Custom mode)
                Canvas(
                    modifier = Modifier.size(tableDiameter)
                ) {
                    val strokeWidth = 18.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    var cursorDeg = -90f - (firstSweep / 2f) - (gapDeg / 2f)
                    seatGroups.forEachIndexed { idx, seat ->
                        val sweep = animatedSweeps[idx]
                        drawArc(
                            color = sliceColorFor(idx, seat.isSelfGroup),
                            startAngle = cursorDeg + (gapDeg / 2f),
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        cursorDeg += sweep + gapDeg
                    }
                }

                // Odometer Share Center Callout inside Table Ring
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = stringResource(R.string.split_bill_your_share_of, totalHeadcount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    RollingNumberText(
                        text = String.format(Locale.US, "HK$%,.2f", breakdown.yourShare),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryColor
                    )
                    if (totalHeadcount > 1) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${stringResource(R.string.split_bill_to_collect)} HK$${String.format(Locale.US, "%,.2f", breakdown.owedToYou)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Seated Participants & Merged Payer Groups orbiting the circular table
                val displaySeats = if (seatGroups.size <= 8) seatGroups else seatGroups.take(8)
                val orbitPx = with(density) { orbitRadiusDp.toPx() }
                displaySeats.forEachIndexed { idx, seat ->
                    val targetAngleDeg = seatMidAngles.getOrElse(idx) {
                        -90f + idx * (360f / displaySeats.size.coerceAtLeast(1))
                    }
                    val animatedAngleDeg by animateFloatAsState(
                        targetValue = targetAngleDeg,
                        animationSpec = VibeMotion.defaultSpatial(),
                        label = "seatAngle_${seat.key}"
                    )
                    val rad = animatedAngleDeg * PI / 180.0
                    val xOff = (orbitPx * cos(rad)).roundToInt()
                    val yOff = (orbitPx * sin(rad)).roundToInt()
                    val accentColor = sliceColorFor(idx, seat.isSelfGroup)
                    val seatLabel = if (seat.isMerged) {
                        "${seat.displayName.take(14)} (${seat.headcount}) · $${String.format(Locale.US, "%.2f", seat.totalShare)}"
                    } else {
                        "${seat.displayName.take(8)} · $${String.format(Locale.US, "%.2f", seat.totalShare)}"
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset { IntOffset(xOff, yOff) }
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = seat.isMerged || !seat.isSelfGroup) {
                                VibeHaptics.selection(view)
                                if (seat.isMerged) {
                                    mergeDialogInitialIds = seat.members.map { it.id }
                                    showMergeGroupDialog = true
                                } else {
                                    seatedIds.remove(seat.members.first().id)
                                }
                            }
                            .padding(2.dp)
                            .testTag("SplitTableSeat_${seat.key}")
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            MergedContactAvatarBadge(
                                members = seat.members,
                                accentColor = accentColor,
                                memberAccentFor = { person, _ ->
                                    val pIdx = seatedParticipants.indexOfFirst { it.id == person.id }.coerceAtLeast(0)
                                    participantAccent(person, pIdx)
                                },
                                size = avatarSize,
                                isDark = isDark
                            )
                            if (!seat.isSelfGroup && !seat.isMerged) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.size(16.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.split_bill_tap_to_remove),
                                            modifier = Modifier.size(10.dp),
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
                        ) {
                            Text(
                                text = seatLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            // Tip / Service Charge Toggle Pills
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.split_bill_tip),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val tipOptions = listOf(0, 10, 15, 20)
                com.example.vibefinance.ui.components.ExpressiveConnectedButtonGroup(
                    items = tipOptions,
                    selectedIndex = tipOptions.indexOf(tipPercent).coerceAtLeast(0),
                    onItemSelected = { idx ->
                        tipPercent = tipOptions[idx]
                    },
                    compact = true,
                    labelProvider = { pct ->
                        if (pct == 0) stringResource(R.string.split_bill_tip_none) else "+$pct%"
                    },
                    modifier = Modifier.fillMaxWidth().testTag("SplitTipGroup")
                )
            }

            // Bench Contacts + Native Selective Contact Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.split_bill_bench_hint),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CompletePressFilledTonalButton(
                            onClick = {
                                VibeHaptics.selection(view)
                                launchContactPickerWithFirstTimePermission()
                            },
                            shapes = AppButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp).testTag("SplitPickContactButton")
                        ) {
                            Icon(Icons.Default.Contacts, contentDescription = null, modifier = Modifier.size(16.dp).postPressIconBounce())
                            Spacer(Modifier.width(5.dp))
                            Text(stringResource(R.string.split_bill_pick_contact), style = MaterialTheme.typography.labelMedium)
                        }
                        CompletePressOutlinedButton(
                            onClick = {
                                VibeHaptics.selection(view)
                                showAddNameDialog = true
                            },
                            shapes = AppButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp).testTag("SplitAddPersonButton")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp).postPressIconBounce())
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.split_bill_add_person), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (benchParticipants.isNotEmpty()) {
                    val benchScroll = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalFadingEdge(benchScroll, 16.dp)
                            .horizontalScroll(benchScroll),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        benchParticipants.forEachIndexed { idx, person ->
                            val isSeated = person.id in seatedIds
                            val badgeColor = slicePalette[idx.mod(slicePalette.size)]
                            @OptIn(ExperimentalFoundationApi::class)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSeated) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSeated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .combinedClickable(
                                        onClick = {
                                            VibeHaptics.selection(view)
                                            if (isSeated) seatedIds.remove(person.id) else seatedIds.add(person.id)
                                        },
                                        onLongClick = {
                                            VibeHaptics.lightTick(view)
                                            editingBenchParticipant = person
                                        }
                                    )
                                    .testTag("SplitBenchChip_${person.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ContactAvatarBadge(
                                        participant = person,
                                        accentColor = badgeColor,
                                        size = 32.dp,
                                        isDark = isDark
                                    )
                                    Text(
                                        text = person.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSeated) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                    AnimatedContent(
                                        targetState = isSeated,
                                        transitionSpec = {
                                            (fadeIn(VibeMotion.fastEffects()) + scaleIn(VibeMotion.fastSpatial(), initialScale = 0.7f))
                                                .togetherWith(fadeOut(VibeMotion.fastEffects()) + scaleOut(VibeMotion.fastSpatial(), targetScale = 0.7f))
                                        },
                                        label = "benchState_${person.id}"
                                    ) { seated ->
                                        Icon(
                                            imageVector = if (seated) Icons.Default.Check else Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = if (seated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.split_bill_avatar_edit_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                    )
                }
            }

            if (seatedParticipants.size >= 2) {
                val activeMergedGroups = seatGroups.filter { it.isMerged }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("SplitGroupBar")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.split_bill_group_section_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.split_bill_group_section_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            CompletePressFilledTonalButton(
                                onClick = {
                                    VibeHaptics.selection(view)
                                    mergeDialogInitialIds = emptyList()
                                    showMergeGroupDialog = true
                                },
                                shapes = AppButtonDefaults.shapes(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp).testTag("SplitMergeGroupButton")
                            ) {
                                Icon(Icons.Default.GroupWork, contentDescription = null, modifier = Modifier.size(16.dp).postPressIconBounce())
                                Spacer(Modifier.width(5.dp))
                                Text(stringResource(R.string.split_bill_group_action), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (activeMergedGroups.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                activeMergedGroups.forEachIndexed { gIdx, grp ->
                                    val gid = grp.groupId ?: return@forEachIndexed
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                                        modifier = Modifier.testTag("SplitActiveGroupChip_$gid")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            MergedContactAvatarBadge(
                                                members = grp.members,
                                                accentColor = sliceColorFor(gIdx + 1, grp.isSelfGroup),
                                                memberAccentFor = { p, _ ->
                                                    val pIdx = seatedParticipants.indexOfFirst { it.id == p.id }.coerceAtLeast(0)
                                                    participantAccent(p, pIdx)
                                                },
                                                size = 24.dp,
                                                isDark = isDark,
                                                showCountBadge = false,
                                                haloColor = MaterialTheme.colorScheme.secondaryContainer
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.split_bill_group_chip_label,
                                                    grp.displayName,
                                                    grp.headcount
                                                ),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1
                                            )
                                            IconButton(
                                                onClick = {
                                                    VibeHaptics.lightTick(view)
                                                    ungroupById(gid)
                                                },
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .testTag("SplitUngroupButton_$gid")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = stringResource(R.string.split_bill_group_ungroup),
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isCustomSplitMode && seatedParticipants.size > 1) {
                SplitCustomAmountsCard(
                    participants = seatedParticipants,
                    seatGroups = seatGroups,
                    amountInputs = customAmountInputs,
                    totalAmount = breakdown.totalAmount,
                    isDark = isDark,
                    sliceColorFor = ::sliceColorFor,
                    onAmountChange = { id, text -> customAmountInputs[id] = text },
                    onUngroup = ::ungroupById,
                    onAssignRemainderToFriends = {
                        val friends = seatedParticipants.drop(1)
                        val allocated = seatedParticipants.sumOf { parsedCustomAmounts[it.id] ?: 0.0 }
                        val rem = (breakdown.totalAmount - allocated).coerceAtLeast(0.0)
                        if (friends.isNotEmpty() && rem >= 0.01) {
                            val remCents = BigDecimal.valueOf(rem).setScale(2, RoundingMode.HALF_UP).movePointRight(2).toLong()
                            val each = remCents / friends.size
                            val extra = (remCents % friends.size).toInt()
                            friends.forEachIndexed { idx, f ->
                                val cur = parsedCustomAmounts[f.id] ?: 0.0
                                val add = BigDecimal.valueOf(each + if (idx < extra) 1L else 0L, 2).toDouble()
                                customAmountInputs[f.id] = String.format(Locale.US, "%.2f", cur + add)
                            }
                        }
                    },
                    onAssignRemainderToSelf = {
                        val allocated = seatedParticipants.sumOf { parsedCustomAmounts[it.id] ?: 0.0 }
                        val rem = (breakdown.totalAmount - allocated).coerceAtLeast(0.0)
                        if (rem >= 0.01) {
                            val curSelf = parsedCustomAmounts["self"] ?: 0.0
                            customAmountInputs["self"] = String.format(Locale.US, "%.2f", curSelf + rem)
                        }
                    },
                    onResetEqual = { seedCustomInputsFromEqual() }
                )
            }

            // Summary + Mark as AA First (no payment required) + Unified Money Back Collection Panel
            val seatedCount = seatedParticipants.size.coerceAtLeast(1)
            val othersCount = (seatedCount - 1).coerceAtLeast(0)
            if (othersCount == 0 && onSaveAaPlan != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.split_bill_mark_hint_select_people),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (transaction.isAaSplit) {
                            CompletePressOutlinedButton(
                                onClick = {
                                    VibeHaptics.selection(view)
                                    onSaveAaPlan(null, 0, null, null)
                                    Toast.makeText(context, context.getString(R.string.split_bill_unmarked_toast), Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                },
                                shapes = AppButtonDefaults.shapes(),
                                modifier = Modifier.fillMaxWidth().testTag("SplitClearAaMarkButton")
                            ) {
                                Text(stringResource(R.string.split_bill_unmark_aa_btn))
                            }
                        }
                    }
                }
            }
            if (othersCount > 0) {
                val perOtherFormatted = String.format(Locale.US, "HK$%,.2f", breakdown.yourShare)
                val owedFormatted = String.format(Locale.US, "HK$%,.2f", breakdown.owedToYou)
                val totalFormatted = String.format(Locale.US, "HK$%,.2f", breakdown.totalAmount)
                val billLabel = transaction.description.ifBlank {
                    com.example.vibefinance.ui.home.getCategoryDisplayName(transaction.category)
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (onSaveAaPlan != null) {
                        val customMapToSave = if (isCustomSplitMode) breakdown.sharesByParticipantId else null
                        val encodedParticipants = encodeAaParticipants(seatedParticipants, customMapToSave)
                        val customUserShareToSave = if (isCustomSplitMode || hasSelfGroup) {
                            breakdown.yourShare.coerceIn(0.0, baseAmount)
                        } else null
                        CompletePressButton(
                            onClick = {
                                VibeHaptics.successConfirm(view)
                                onSaveAaPlan(seatedCount, tipPercent, encodedParticipants, customUserShareToSave)
                                Toast.makeText(context, context.getString(R.string.split_bill_marked_saved), Toast.LENGTH_SHORT).show()
                                onDismiss()
                            },
                            shapes = AppButtonDefaults.largeShapes(),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("SplitSaveAaMarkButton")
                        ) {
                            Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(18.dp).postPressIconBounce())
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (transaction.isAaSplit) R.string.split_bill_update_aa_btn else R.string.split_bill_mark_aa_btn,
                                    owedFormatted
                                ),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (transaction.isAaSplit) {
                            CompletePressTextButton(
                                onClick = {
                                    VibeHaptics.selection(view)
                                    onSaveAaPlan(null, 0, null, null)
                                    Toast.makeText(context, context.getString(R.string.split_bill_unmarked_toast), Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                },
                                shapes = AppButtonDefaults.shapes(),
                                modifier = Modifier.align(Alignment.End).testTag("SplitClearAaMarkButton")
                            ) {
                                Text(stringResource(R.string.split_bill_unmark_aa_btn))
                            }
                        }
                    }

                    CompletePressFilledTonalButton(
                        onClick = {
                            VibeHaptics.successConfirm(view)
                            val shareMessage = context.getString(
                                R.string.split_bill_share_message,
                                billLabel,
                                totalFormatted,
                                seatedCount,
                                perOtherFormatted,
                                owedFormatted
                            )
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareMessage)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.split_bill_title)))
                        },
                        shapes = AppButtonDefaults.largeShapes(),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp).postPressIconBounce())
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.split_bill_request_btn, owedFormatted, othersCount),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (onRecordReimbursement != null) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("SplitMoneyBackPanel")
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
                                        text = stringResource(R.string.reimbursement_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val deltaFromOwed = alreadyRecoveredTotal - breakdown.owedToYou
                                    Surface(
                                        shape = CircleShape,
                                        color = if (alreadyRecoveredTotal > 0.0) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHighest
                                    ) {
                                        val progressStr = when {
                                            alreadyRecoveredTotal <= 0.0 -> stringResource(
                                                R.string.split_bill_collected_summary_none,
                                                breakdown.owedToYou
                                            )
                                            deltaFromOwed >= 0.01 -> stringResource(
                                                R.string.split_bill_collected_summary_over,
                                                alreadyRecoveredTotal,
                                                deltaFromOwed
                                            )
                                            else -> stringResource(
                                                R.string.split_bill_collected_summary_partial,
                                                alreadyRecoveredTotal,
                                                (breakdown.owedToYou - alreadyRecoveredTotal).coerceAtLeast(0.0)
                                            )
                                        }
                                        Text(
                                            text = progressStr,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (alreadyRecoveredTotal > 0.0) MaterialTheme.colorScheme.onSecondaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                if (transaction.isExcludedFromDailyBudget) {
                                    Text(
                                        stringResource(R.string.reimbursement_excluded_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // Who is handing money back? (All remaining OR individual friend e.g. HK$197)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedPayerId == null,
                                        onClick = {
                                            VibeHaptics.lightTick(view)
                                            selectedPayerId = null
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(R.string.split_bill_collect_all_remaining),
                                                maxLines = 1
                                            )
                                        },
                                        shape = CircleShape
                                    )
                                    collectibleGroups.forEachIndexed { gIdx, grp ->
                                        val isPicked = selectedPayerId == grp.key
                                        val amtStr = String.format(Locale.US, "%.0f", grp.totalShare)
                                        val chipLabel = if (grp.isMerged) {
                                            "${grp.displayName.take(14)} · ${stringResource(R.string.split_bill_people_chip, grp.headcount)} ($$amtStr)"
                                        } else {
                                            "${grp.displayName.take(8)} ($$amtStr)"
                                        }
                                        FilterChip(
                                            selected = isPicked,
                                            onClick = {
                                                VibeHaptics.lightTick(view)
                                                selectedPayerId = grp.key
                                            },
                                            leadingIcon = if (grp.isMerged) {
                                                {
                                                    MergedContactAvatarBadge(
                                                        members = grp.members,
                                                        accentColor = sliceColorFor(gIdx + 1, false),
                                                        memberAccentFor = { p, _ ->
                                                            val pIdx = seatedParticipants.indexOfFirst { it.id == p.id }.coerceAtLeast(0)
                                                            participantAccent(p, pIdx)
                                                        },
                                                        size = 20.dp,
                                                        isDark = isDark,
                                                        showCountBadge = false
                                                    )
                                                }
                                            } else null,
                                            label = {
                                                Text(
                                                    text = chipLabel,
                                                    maxLines = 1
                                                )
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("SplitPayerChip_${grp.key}")
                                        )
                                    }
                                }

                                // Actual received amount (e.g. friend gives HK$200 instead of HK$197)
                                val parsedInput = collectedInputText.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                                OutlinedTextField(
                                    value = collectedInputText,
                                    onValueChange = { next ->
                                        val filtered = next.filter { it.isDigit() || it == '.' }
                                        if (filtered.count { it == '.' } <= 1) {
                                            collectedInputText = filtered
                                            submissionError = null
                                        }
                                    },
                                    enabled = !isSubmitting,
                                    label = { Text(stringResource(R.string.split_bill_actual_received_label)) },
                                    prefix = { Text("HK$") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("SplitCollectedAmountInput")
                                )

                                // 1-tap Exact vs Rounded-up chips (e.g. HK$197.00 -> HK$200.00)
                                val roundUps = remember(selectedExpectedAmount) {
                                    suggestRoundUpTargets(selectedExpectedAmount)
                                }
                                if (selectedExpectedAmount > 0.0) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val exactFmt = String.format(Locale.US, "%.2f", selectedExpectedAmount)
                                        FilterChip(
                                            selected = parsedInput != null && abs(parsedInput - selectedExpectedAmount) < 0.005,
                                            onClick = {
                                                VibeHaptics.lightTick(view)
                                                collectedInputText = exactFmt
                                            },
                                            label = {
                                                Text(stringResource(R.string.split_bill_chip_exact, exactFmt))
                                            },
                                            shape = CircleShape
                                        )
                                        roundUps.forEach { target ->
                                            val targetFmt = if (target % 1.0 == 0.0) String.format(Locale.US, "%.0f", target)
                                            else String.format(Locale.US, "%.2f", target)
                                            FilterChip(
                                                selected = parsedInput != null && abs(parsedInput - target) < 0.005,
                                                onClick = {
                                                    VibeHaptics.lightTick(view)
                                                    collectedInputText = String.format(Locale.US, "%.2f", target)
                                                },
                                                label = {
                                                    Text(stringResource(R.string.split_bill_chip_roundup, targetFmt))
                                                },
                                                shape = CircleShape,
                                                modifier = Modifier.testTag("SplitRoundUpChip_$targetFmt")
                                            )
                                        }
                                    }
                                }

                                if (parsedInput != null && selectedExpectedAmount > 0.0) {
                                    val diff = parsedInput - selectedExpectedAmount
                                    if (diff >= 0.01) {
                                        Text(
                                            text = stringResource(R.string.split_bill_overpaid_hint, diff, selectedExpectedAmount),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else if (diff <= -0.01) {
                                        Text(
                                            text = stringResource(R.string.split_bill_underpaid_hint, abs(diff)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Receiving Account Choice (never trapped on Credit Card!)
                                if (eligibleAccounts.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AccountBalanceWallet,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.split_bill_receiving_account),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            eligibleAccounts.forEach { acc ->
                                                val chosen = acc.id == selectedAccountId
                                                FilterChip(
                                                    selected = chosen,
                                                    onClick = {
                                                        VibeHaptics.lightTick(view)
                                                        selectedAccountId = acc.id
                                                    },
                                                    label = { Text(acc.name, maxLines = 1) },
                                                    shape = CircleShape,
                                                    modifier = Modifier.testTag("SplitAccountChip_${acc.id}")
                                                )
                                            }
                                        }
                                    }
                                }

                                submissionError?.let { err ->
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.testTag("SplitReimbursementError")
                                    )
                                }

                                val validAmt = parsedInput?.let {
                                    runCatching {
                                        BigDecimal.valueOf(it).setScale(2, RoundingMode.HALF_UP)
                                    }.getOrNull()
                                }?.takeIf { it > BigDecimal.ZERO }

                                val btnAmountStr = String.format(
                                    Locale.US,
                                    "HK$%,.2f",
                                    validAmt?.toDouble() ?: breakdown.owedToYou
                                )
                                CompletePressFilledTonalButton(
                                    enabled = !isSubmitting && validAmt != null && eligibleAccounts.any { it.id == selectedAccountId },
                                    onClick = {
                                        val amountToSave = validAmt?.toDouble() ?: return@CompletePressFilledTonalButton
                                        val payerLabel = selectedPayerId?.let { key ->
                                            collectibleGroups.firstOrNull { it.key == key }?.displayName
                                                ?: allParticipantsById[key]?.name
                                        } ?: collectibleGroups.joinToString(", ") { it.displayName }
                                            .ifBlank { seatedParticipants.drop(1).joinToString(", ") { it.name } }
                                        val desc = "$billLabel (${context.getString(R.string.split_bill_action)}: $payerLabel)"
                                        val reqId = UUID.randomUUID().toString()
                                        submissionError = null
                                        activeReimbursementRequestId = reqId
                                        onRecordReimbursement(reqId, amountToSave, selectedAccountId, desc)
                                    },
                                    shapes = AppButtonDefaults.shapes(),
                                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("SplitRecordReimbursementButton")
                                ) {
                                    if (isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp).postPressIconBounce())
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.split_bill_record_reimbursement, btnAmountStr),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
