package com.example.vibefinance.ui.history

import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.TransactionEntity
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs

enum class HistoryKind { ALL, EXPENSE, INCOME, TRANSFER, ADJUSTMENT, REIMBURSEMENT }
data class HistoryQuery(
    val text: String = "", val account: Long? = null, val category: String? = null,
    val kind: HistoryKind = HistoryKind.ALL, val from: String = "", val through: String = "",
    val minimum: String = "", val maximum: String = ""
) {
    fun valid(): Boolean {
        val fromDate = date(from) ?: return false
        val throughDate = date(through) ?: return false
        val minVal = number(minimum) ?: return false
        val maxVal = number(maximum) ?: return false
        return (from.isBlank() || through.isBlank() || fromDate <= throughDate) &&
            (minimum.isBlank() || maximum.isBlank() || minVal <= maxVal)
    }
    private fun date(value: String): LocalDate? = if (value.isBlank()) LocalDate.MIN else runCatching { LocalDate.parse(value) }.getOrNull()?.takeIf { it.year in 1..9999 }
    private fun number(value: String): Double? = if (value.isBlank()) 0.0 else value.replace(",", "").toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
    fun apply(transactions: List<TransactionEntity>, accounts: List<AccountEntity>, zone: ZoneId = ZoneId.systemDefault()): List<TransactionEntity> {
        val fromDate = date(from) ?: return emptyList()
        val throughDate = date(through) ?: return emptyList()
        val lower = number(minimum) ?: return emptyList()
        val upperRaw = number(maximum) ?: return emptyList()
        if (from.isNotBlank() && through.isNotBlank() && fromDate > throughDate) return emptyList()
        if (minimum.isNotBlank() && maximum.isNotBlank() && lower > upperRaw) return emptyList()
        val start = if (from.isBlank()) Long.MIN_VALUE else fromDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = if (through.isBlank()) Long.MAX_VALUE else throughDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val upper = if (maximum.isBlank()) Double.POSITIVE_INFINITY else upperRaw
        val byId = accounts.associateBy { it.id }
        val words = text.trim().lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotEmpty() }
        return transactions.filter { tx ->
            val matchKind = when (kind) {
                HistoryKind.ALL -> true
                HistoryKind.ADJUSTMENT -> tx.isBalanceAdjustment
                HistoryKind.TRANSFER -> tx.toAccountId != null && !tx.isBalanceAdjustment
                HistoryKind.EXPENSE -> tx.toAccountId == null && !tx.isBalanceAdjustment && tx.amount > 0
                HistoryKind.REIMBURSEMENT -> tx.isReimbursement
                HistoryKind.INCOME -> !tx.isReimbursement && tx.toAccountId == null && !tx.isBalanceAdjustment && tx.amount < 0
            }
            val amount = abs(if (tx.isBalanceAdjustment) tx.balanceAdjustmentDelta ?: tx.amount else tx.amount)
            val search = listOf(tx.description, tx.category, byId[tx.accountId]?.name.orEmpty(),
                byId[tx.accountId]?.nickname.orEmpty(), byId[tx.toAccountId]?.name.orEmpty(),
                byId[tx.toAccountId]?.nickname.orEmpty(), String.format(Locale.US, "%.2f", amount),
                String.format(Locale.US, "%,.2f", amount)).joinToString(" ").lowercase(Locale.ROOT)
            matchKind && (account == null || tx.accountId == account || tx.toAccountId == account) &&
                (category == null || tx.category.equals(category, true)) && tx.timestamp >= start && tx.timestamp < end &&
                amount >= lower && amount <= upper && words.all { search.contains(it) }
        }
    }
}
