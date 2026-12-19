@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.history

import com.example.vibefinance.ui.components.CompletePressTextButton
import com.example.vibefinance.ui.components.postPressIconBounce
import com.example.vibefinance.ui.common.horizontalFadingEdge

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
    val isSelf: Boolean = false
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

private const val SPLIT_BENCH_PREFS = "split_amount_bench"
private const val SPLIT_BENCH_KEY = "participants_v1"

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
            SplitParticipant(id = id, name = name, photoPath = photoPath, isSelf = false)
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
        })
    }
    CoordinatedPreferences.get(context, SPLIT_BENCH_PREFS)
        .edit()
        .putString(SPLIT_BENCH_KEY, array.toString())
        .apply()
}

/**
 * Resolves display name and high-fidelity contact photo matching the user's Contacts app (handling
 * Samsung/Android PHOTO_URI & PHOTO_THUMBNAIL_URI streams as well as legacy Contact photo streams).
 */
private suspend fun resolvePickedContact(context: Context, contactUri: Uri): SplitParticipant? =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val canonicalUri = runCatching {
            ContactsContract.Contacts.lookupContact(resolver, contactUri) ?: contactUri
        }.getOrDefault(contactUri)

        var contactId: String? = null
        var displayName: String? = null
        var photoUriStr: String? = null
        var thumbnailUriStr: String? = null

        val projection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.DISPLAY_NAME,
            ContactsContract.Contacts.PHOTO_URI,
            ContactsContract.Contacts.PHOTO_THUMBNAIL_URI
        )

        fun readFromUri(target: Uri) {
            runCatching {
                resolver.query(target, projection, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        fun optStr(col: String): String? {
                            val idx = cursor.getColumnIndex(col)
                            return if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                        }
                        if (contactId == null) contactId = optStr(ContactsContract.Contacts._ID)
                        if (displayName == null) {
                            displayName = optStr(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                                ?: optStr(ContactsContract.Contacts.DISPLAY_NAME)
                        }
                        if (photoUriStr == null) photoUriStr = optStr(ContactsContract.Contacts.PHOTO_URI)
                        if (thumbnailUriStr == null) thumbnailUriStr = optStr(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI)
                    }
                }
            }
        }

        readFromUri(canonicalUri)
        if (displayName == null && canonicalUri != contactUri) {
            readFromUri(contactUri)
        }

        val safeName = displayName?.trim()?.takeIf { it.isNotBlank() } ?: return@withContext null
        val stableId = "contact:${contactId ?: safeName}"
        val dir = File(context.filesDir, "split_contacts").apply { if (!exists()) mkdirs() }
        val filePrefix = "avatar_${stableId.hashCode()}"
        val outFile = File(dir, "${filePrefix}_${System.currentTimeMillis()}.png")

        var savedPhotoPath: String? = dir.listFiles()
            ?.firstOrNull { it.name.startsWith(filePrefix) && it.length() > 0L }
            ?.absolutePath

        val rawPhotoBytes: ByteArray? = listOfNotNull(
            photoUriStr?.let { uri -> runCatching { resolver.openInputStream(Uri.parse(uri))?.use { it.readBytes() } }.getOrNull() },
            thumbnailUriStr?.let { uri -> runCatching { resolver.openInputStream(Uri.parse(uri))?.use { it.readBytes() } }.getOrNull() },
            runCatching {
                ContactsContract.Contacts.openContactPhotoInputStream(resolver, canonicalUri, true)
                    ?.use { it.readBytes() }
            }.getOrNull(),
            runCatching {
                ContactsContract.Contacts.openContactPhotoInputStream(resolver, contactUri, false)
                    ?.use { it.readBytes() }
            }.getOrNull()
        ).firstOrNull { it.isNotEmpty() }

        if (rawPhotoBytes != null) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(rawPhotoBytes, 0, rawPhotoBytes.size, bounds)
                var sampleSize = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 512) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bmp = BitmapFactory.decodeByteArray(rawPhotoBytes, 0, rawPhotoBytes.size, decodeOpts)
                if (bmp != null) {
                    // Replace stale avatar files so contact photo updates reflect immediately
                    dir.listFiles()?.filter { it.name.startsWith(filePrefix) }?.forEach { it.delete() }
                    FileOutputStream(outFile).use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                    }
                    bmp.recycle()
                    if (outFile.exists() && outFile.length() > 0L) {
                        savedPhotoPath = outFile.absolutePath
                    }
                }
            }
        }

        SplitParticipant(id = stableId, name = safeName, photoPath = savedPhotoPath, isSelf = false)
    }

@Composable
private fun ContactAvatarBadge(
    participant: SplitParticipant,
    accentColor: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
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
        color = if (participant.isSelf) MaterialTheme.colorScheme.primary else accentColor.copy(alpha = 0.20f),
        border = BorderStroke(
            width = 2.dp,
            color = if (participant.isSelf) MaterialTheme.colorScheme.primary else accentColor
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
            } else {
                val initial = participant.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = (size.value * 0.42f).sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (participant.isSelf) MaterialTheme.colorScheme.onPrimary else accentColor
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
    onRecordReimbursement: ((requestId: String, amount: Double, accountId: Long, description: String) -> Unit)? = null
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
    val seatedIds = remember(transaction.id) {
        mutableStateListOf("self")
    }
    var tipPercent by remember(transaction.id) { mutableIntStateOf(0) }
    var showAddNameDialog by remember { mutableStateOf(false) }
    var manualNameInput by remember { mutableStateOf("") }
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
                    if (existingIdx >= 0) {
                        benchParticipants[existingIdx] = picked
                    } else {
                        benchParticipants.add(0, picked)
                    }
                    saveBench(context, benchParticipants)
                    if (picked.id !in seatedIds) {
                        // Replace a generic guest placeholder if present so chosen total count stays intact
                        val firstGuestIdx = seatedIds.indexOfFirst { it.startsWith(GUEST_PREFIX) }
                        if (firstGuestIdx > 0) seatedIds[firstGuestIdx] = picked.id
                        else seatedIds.add(picked.id)
                    }
                } else {
                    Toast.makeText(context, contactErrorMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val allParticipantsById = remember(selfParticipant, benchParticipants.toList(), seatedIds.toList()) {
        buildMap {
            put(selfParticipant.id, selfParticipant)
            benchParticipants.forEach { put(it.id, it) }
            seatedIds.filter { it.startsWith(GUEST_PREFIX) }.forEach { gid ->
                val num = gid.removePrefix(GUEST_PREFIX).toIntOrNull() ?: 1
                put(gid, guestParticipant(num))
            }
        }
    }
    val seatedParticipants = seatedIds.mapNotNull { allParticipantsById[it] }
    val baseAmount = abs(transaction.amount)
    val breakdown = remember(baseAmount, tipPercent, seatedIds.toList()) {
        calculateExactSplitShares(baseAmount, tipPercent, seatedParticipants.map { it.id })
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
    val selectedExpectedAmount = remember(selectedPayerId, breakdown, remainingCollect) {
        val pid = selectedPayerId
        if (pid != null) breakdown.sharesByParticipantId[pid] ?: remainingCollect
        else remainingCollect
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

    if (showAddNameDialog) {
        AlertDialog(
            onDismissRequest = { showAddNameDialog = false },
            title = { Text(stringResource(R.string.split_bill_add_person)) },
            text = {
                OutlinedTextField(
                    value = manualNameInput,
                    onValueChange = { manualNameInput = it },
                    placeholder = { Text(stringResource(R.string.split_bill_add_person_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                CompletePressButton(
                    onClick = {
                        val trimmed = manualNameInput.trim()
                        if (trimmed.isNotEmpty()) {
                            val person = SplitParticipant(
                                id = "manual:${UUID.randomUUID()}",
                                name = trimmed
                            )
                            benchParticipants.add(0, person)
                            saveBench(context, benchParticipants)
                            val firstGuestIdx = seatedIds.indexOfFirst { it.startsWith(GUEST_PREFIX) }
                            if (firstGuestIdx > 0) seatedIds[firstGuestIdx] = person.id
                            else seatedIds.add(person.id)
                            manualNameInput = ""
                            showAddNameDialog = false
                        }
                    },
                    shapes = AppButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.btn_save))
                }
            },
            dismissButton = {
                CompletePressTextButton(
                    onClick = { showAddNameDialog = false },
                    shapes = AppButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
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
            }

            // Remold UI Circular Table with animated arc slices & spring-positioned avatars
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(256.dp),
                contentAlignment = Alignment.Center
            ) {
                val density = LocalDensity.current
                val tableDiameter = minOf(maxWidth - 96.dp, 168.dp).coerceAtLeast(132.dp)
                val avatarSize = 44.dp
                val orbitRadiusDp = tableDiameter / 2f + 34.dp
                val count = seatedParticipants.size.coerceAtLeast(1)
                val gapDeg = if (count > 1) 4f else 0f
                val sliceSweepDeg by animateFloatAsState(
                    targetValue = (360f / count) - gapDeg,
                    animationSpec = VibeMotion.defaultSpatial(),
                    label = "tableSliceSweep"
                )

                // Table ring slices
                Canvas(
                    modifier = Modifier.size(tableDiameter)
                ) {
                    val strokeWidth = 18.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    seatedParticipants.forEachIndexed { idx, person ->
                        val stepDeg = 360f / count
                        val startDeg = -90f + idx * stepDeg + (gapDeg / 2f)
                        drawArc(
                            color = sliceColorFor(idx, person.isSelf),
                            startAngle = startDeg,
                            sweepAngle = sliceSweepDeg.coerceAtLeast(4f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                // Odometer Share Center Callout inside Table Ring
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = stringResource(R.string.split_bill_your_share_of, count),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    RollingNumberText(
                        text = String.format(Locale.US, "HK$%,.2f", breakdown.yourShare),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryColor
                    )
                    if (count > 1) {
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

                // Seated Participants orbiting the circular table (show up to 8 cleanly to avoid clutter, full list on bench/below)
                val displaySeats = if (seatedParticipants.size <= 8) seatedParticipants
                else seatedParticipants.take(8)
                val orbitPx = with(density) { orbitRadiusDp.toPx() }
                displaySeats.forEachIndexed { idx, person ->
                    val targetAngleDeg = -90f + idx * (360f / displaySeats.size.coerceAtLeast(1))
                    val animatedAngleDeg by animateFloatAsState(
                        targetValue = targetAngleDeg,
                        animationSpec = VibeMotion.defaultSpatial(),
                        label = "seatAngle_${person.id}"
                    )
                    val rad = animatedAngleDeg * PI / 180.0
                    val xOff = (orbitPx * cos(rad)).roundToInt()
                    val yOff = (orbitPx * sin(rad)).roundToInt()
                    val accentColor = sliceColorFor(idx, person.isSelf)
                    val personShare = breakdown.sharesByParticipantId[person.id] ?: 0.0

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset { IntOffset(xOff, yOff) }
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !person.isSelf) {
                                VibeHaptics.selection(view)
                                seatedIds.remove(person.id)
                            }
                            .padding(2.dp)
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            ContactAvatarBadge(
                                participant = person,
                                accentColor = accentColor,
                                size = avatarSize
                            )
                            if (!person.isSelf) {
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
                                text = "${person.name.take(8)} · $${String.format(Locale.US, "%.2f", personShare)}",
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 10, 15, 20).forEach { pct ->
                        val selected = tipPercent == pct
                        FilterChip(
                            selected = selected,
                            onClick = {
                                VibeHaptics.lightTick(view)
                                tipPercent = pct
                            },
                            label = {
                                Text(
                                    text = if (pct == 0) stringResource(R.string.split_bill_tip_none) else "+$pct%",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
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
                                contactPickerLauncher.launch(null)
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
                                    .clickable {
                                        VibeHaptics.selection(view)
                                        if (isSeated) seatedIds.remove(person.id) else seatedIds.add(person.id)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ContactAvatarBadge(
                                        participant = person,
                                        accentColor = badgeColor,
                                        size = 32.dp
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
                }
            }

            // Summary + Unified Real-World Money Back Collection Panel (supports 197 -> 200 rounding,
            // individual friend repayments, account choice, and live progress across multiple repayments)
            val seatedCount = seatedParticipants.size.coerceAtLeast(1)
            val othersCount = (seatedCount - 1).coerceAtLeast(0)
            if (othersCount > 0) {
                val perOtherFormatted = String.format(Locale.US, "HK$%,.2f", breakdown.yourShare)
                val owedFormatted = String.format(Locale.US, "HK$%,.2f", breakdown.owedToYou)
                val totalFormatted = String.format(Locale.US, "HK$%,.2f", breakdown.totalAmount)
                val billLabel = transaction.description.ifBlank {
                    com.example.vibefinance.ui.home.getCategoryDisplayName(transaction.category)
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CompletePressButton(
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
                        modifier = Modifier.fillMaxWidth().height(48.dp)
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
                                    seatedParticipants.drop(1).forEach { friend ->
                                        val isPicked = selectedPayerId == friend.id
                                        val shareAmt = breakdown.sharesByParticipantId[friend.id] ?: 0.0
                                        FilterChip(
                                            selected = isPicked,
                                            onClick = {
                                                VibeHaptics.lightTick(view)
                                                selectedPayerId = friend.id
                                            },
                                            label = {
                                                Text(
                                                    text = "${friend.name.take(8)} ($${String.format(Locale.US, "%.0f", shareAmt)})",
                                                    maxLines = 1
                                                )
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("SplitPayerChip_${friend.id}")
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
                                        val payerLabel = selectedPayerId?.let { allParticipantsById[it]?.name }
                                            ?: seatedParticipants.drop(1).joinToString(", ") { it.name }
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
