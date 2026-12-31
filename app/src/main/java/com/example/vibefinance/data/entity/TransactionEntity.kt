package com.example.vibefinance.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["toAccountId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("accountId"),
        Index("toAccountId")
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val category: String,
    val timestamp: Long,
    val accountId: Long,
    val toAccountId: Long? = null, // Set for transfers (moves from accountId -> toAccountId)
    val isExcludedFromDailyBudget: Boolean = false,
    val description: String = "",
    val installmentNumber: Int? = null, // Current installment index (e.g. 1 for 1st installment)
    val totalInstallments: Int? = null, // Total installment count (e.g. 12)
    val groupId: String? = null, // Groups related installment transactions
    val isBalanceAdjustment: Boolean = false,
    val balanceAdjustmentDelta: Double? = null, // Exact account-balance change, independent of account type
    // A credit-card balance is debt, so its signed change differs from Cash/Bank/Debit.
    // Keep the account types used when this entry affected balances: editing an account's
    // type later must not reinterpret its earlier History entries or reversal amounts.
    val sourceWasCreditCard: Boolean? = null,
    val destinationWasCreditCard: Boolean? = null,
    val customIcon: String? = null, // Optional emoji or stable built-in symbol identifier
    val reimbursementOf: Long? = null, // Optional original expense reference.
    val isUnlinkedReimbursement: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationName: String? = null,
    val startLatitude: Double? = null,
    val startLongitude: Double? = null,
    val startLocationName: String? = null,
    val statementCycleOffset: Int? = null, // Relative to the cycle of the original transaction date
    val notificationPackage: String? = null,
    val notificationTitle: String? = null,
    val notificationText: String? = null,
    val receiptImagePath: String? = null,
    val aaSplitCount: Int? = null, // When > 1, marks this expense as an AA split (even before any repayment arrives)
    val aaTipPercent: Int = 0, // Optional service/tip % saved with the AA plan
    val aaParticipantNames: String? = null, // Optional JSON array of seated participants [{id,name,presetIcon,colorIndex,customAmount}]
    val aaUserShare: Double? = null // Optional custom amount for the user's own AA share (counted toward daily budget)
) {
    val isReimbursement: Boolean get() = reimbursementOf != null || isUnlinkedReimbursement
    val isAaSplit: Boolean get() = (aaSplitCount ?: 0) > 1

    /**
     * Effective amount of this expense that belongs to the user (used for daily & period budget usage).
     * When marked as AA, only the user's own share counts toward budget usage instead of the full bill.
     */
    fun effectiveAaUserShare(): Double {
        val total = kotlin.math.abs(amount)
        if (!isAaSplit) return total
        val explicit = aaUserShare?.takeIf { it.isFinite() && it >= 0.0 }
        if (explicit != null) return explicit.coerceIn(0.0, total)
        val count = aaSplitCount?.takeIf { it in 2..20 } ?: return total
        val totalCents = java.math.BigDecimal.valueOf(total).setScale(2, java.math.RoundingMode.HALF_UP)
            .movePointRight(2).toLong().coerceAtLeast(0L)
        val baseCents = totalCents / count
        val remainder = if (totalCents % count > 0L) 1L else 0L
        return java.math.BigDecimal.valueOf(baseCents + remainder, 2).toDouble()
    }
}
