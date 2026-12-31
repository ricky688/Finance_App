package com.example.vibefinance.util

import com.example.vibefinance.data.entity.TransactionEntity
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId

/** Linked or standalone expense credits, never ordinary earnings. */
object Reimbursements {
    fun isExpense(tx: TransactionEntity) = tx.amount.isFinite() && tx.amount > 0 && tx.toAccountId == null && !tx.isBalanceAdjustment && !tx.isReimbursement
    fun expenseOnOrBeforeDay(expenseAt: Long, receivedAt: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean =
        !Instant.ofEpochMilli(expenseAt).atZone(zone).toLocalDate()
            .isAfter(Instant.ofEpochMilli(receivedAt).atZone(zone).toLocalDate())

    // Compare at HKD cent precision, including legacy fractional installment amounts.
    fun outstanding(expense: TransactionEntity, records: List<TransactionEntity>): BigDecimal =
        BigDecimal.valueOf(expense.amount).setScale(2, RoundingMode.HALF_UP).add(records.filter { it.reimbursementOf == expense.id }
            .fold(BigDecimal.ZERO) { sum, tx -> sum.add(BigDecimal.valueOf(tx.amount).setScale(2, RoundingMode.HALF_UP)) }).max(BigDecimal.ZERO)

    /**
     * Computes each transaction's effective signed budget amount (positive = spend, negative = credit)
     * so AA-marked expenses only deduct the user's own share from daily/period budgets, while linked
     * repayments up to the expected AA receivable settle without double-crediting the budget.
     * Any repayment amount received above the expected AA receivable still credits the budget.
     */
    fun effectiveBudgetAmounts(transactions: List<TransactionEntity>): Map<TransactionEntity, Double> {
        val byId = transactions.filter { it.id > 0L }.associateBy { it.id }
        val result = java.util.IdentityHashMap<TransactionEntity, Double>(transactions.size)
        val aaExpectedOwed = HashMap<Long, Double>()

        for (tx in transactions) {
            if (tx.isAaSplit && isExpense(tx)) {
                val userShare = tx.effectiveAaUserShare()
                result[tx] = userShare
                if (tx.id > 0L) {
                    aaExpectedOwed[tx.id] = (tx.amount - userShare).coerceAtLeast(0.0)
                }
            } else if (!tx.isReimbursement) {
                result[tx] = tx.amount
            }
        }

        val linkedByParent = transactions
            .filter { it.isReimbursement && it.reimbursementOf != null }
            .groupBy { it.reimbursementOf!! }

        // Unlinked reimbursements credit budget in full.
        for (tx in transactions) {
            if (tx.isReimbursement && tx.reimbursementOf == null) {
                result[tx] = tx.amount
            }
        }

        for ((parentId, repayments) in linkedByParent) {
            val parent = byId[parentId]
            val expectedOwed = aaExpectedOwed[parentId]
            if (parent == null || expectedOwed == null) {
                for (r in repayments) {
                    result[r] = r.amount
                }
            } else {
                var absorbed = 0.0
                for (r in repayments.sortedWith(compareBy<TransactionEntity> { it.timestamp }.thenBy { it.id })) {
                    val received = (-r.amount).coerceAtLeast(0.0)
                    val remainingAnticipated = (expectedOwed - absorbed).coerceAtLeast(0.0)
                    val absorbedNow = minOf(received, remainingAnticipated)
                    absorbed += absorbedNow
                    val excessBonus = (received - absorbedNow).coerceAtLeast(0.0)
                    result[r] = -excessBonus
                }
            }
        }

        return result
    }

    fun validate(records: List<TransactionEntity>) {
        records.filter { it.isReimbursement }.forEach {
            require(it.amount.isFinite() && it.amount < 0 && BigDecimal.valueOf(it.amount).stripTrailingZeros().scale() <= 2 &&
                it.toAccountId == null && !it.isBalanceAdjustment)
            require(!it.isUnlinkedReimbursement || it.reimbursementOf == null)
        }
        val byId = records.associateBy { it.id }
        records.mapNotNull { tx -> tx.reimbursementOf?.let { it to tx } }.groupBy({ it.first }, { it.second }).forEach { (id, credits) ->
            val expense = requireNotNull(byId[id]) { "A reimbursed expense cannot be removed before its repayments" }
            require(isExpense(expense)) { "Repayments must reference an expense" }
            require(credits.all { it.id != id && it.amount.isFinite() && it.amount < 0 && BigDecimal.valueOf(it.amount).stripTrailingZeros().scale() <= 2 && expenseOnOrBeforeDay(expense.timestamp, it.timestamp) && it.toAccountId == null && !it.isBalanceAdjustment && it.isExcludedFromDailyBudget == expense.isExcludedFromDailyBudget })

        }
    }
}
