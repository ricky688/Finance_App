package com.example.vibefinance.ui.home

import com.example.vibefinance.data.entity.TransactionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal data class SpendingTrendDay(val date: LocalDate, val daily: Double, val nonDaily: Double)

internal data class IncomeTrendDay(
    val date: LocalDate,
    val total: Double,
    val count: Int,
    val topCategory: String? = null,
)

internal fun spendingTrendDays(
    transactions: List<TransactionEntity>,
    days: List<LocalDate>,
    zone: ZoneId,
): List<SpendingTrendDay> {
    val daily = days.associateWith { 0.0 }.toMutableMap()
    val nonDaily = days.associateWith { 0.0 }.toMutableMap()
    val budgetAmounts = com.example.vibefinance.util.Reimbursements.effectiveBudgetAmounts(transactions)
    transactions.forEach { tx ->
        if (tx.toAccountId != null || tx.isBalanceAdjustment || !tx.amount.isFinite() || (tx.amount <= 0 && !tx.isReimbursement)) return@forEach
        val date = Instant.ofEpochMilli(tx.timestamp).atZone(zone).toLocalDate()
        if (date !in daily) return@forEach
        val target = if (tx.isExcludedFromDailyBudget) nonDaily else daily
        target[date] = target.getValue(date) + (budgetAmounts[tx] ?: tx.amount)
    }
    return days.map { SpendingTrendDay(it, daily.getValue(it).coerceAtLeast(0.0), nonDaily.getValue(it).coerceAtLeast(0.0)) }
}

/** Genuine daily income totals (negative amounts), strictly excluding transfers, balance adjustments and reimbursements. */
internal fun incomeTrendDays(
    transactions: List<TransactionEntity>,
    days: List<LocalDate>,
    zone: ZoneId,
): List<IncomeTrendDay> {
    val totals = days.associateWith { 0.0 }.toMutableMap()
    val counts = days.associateWith { 0 }.toMutableMap()
    val byCategory = days.associateWith { mutableMapOf<String, Double>() }
    transactions.forEach { tx ->
        if (tx.toAccountId != null || tx.isBalanceAdjustment || tx.isReimbursement || !tx.amount.isFinite() || tx.amount >= 0.0) return@forEach
        val date = Instant.ofEpochMilli(tx.timestamp).atZone(zone).toLocalDate()
        if (date !in totals) return@forEach
        val positive = -tx.amount
        totals[date] = totals.getValue(date) + positive
        counts[date] = counts.getValue(date) + 1
        val cat = tx.category.trim().ifBlank { "Income" }
        val catMap = byCategory.getValue(date)
        catMap[cat] = (catMap[cat] ?: 0.0) + positive
    }
    return days.map { date ->
        val topCat = byCategory.getValue(date).maxByOrNull { it.value }?.key
        IncomeTrendDay(
            date = date,
            total = totals.getValue(date).coerceAtLeast(0.0),
            count = counts.getValue(date),
            topCategory = topCat,
        )
    }
}
