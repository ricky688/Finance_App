package com.example.vibefinance.data.repository

import com.example.vibefinance.data.InMemoryDatabase
import com.example.vibefinance.data.entity.BudgetEntity
import com.example.vibefinance.data.entity.RolloverMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BudgetRepository @Inject constructor() {

    companion object {
        private val currentDateState = MutableStateFlow(LocalDate.now())

        /** Call from Activity.onResume() or tests so idle processes recalculate immediately after midnight. */
        fun refreshForCurrentDate(date: LocalDate = LocalDate.now()) {
            if (currentDateState.value != date) {
                currentDateState.value = date
            }
        }
    }

    private fun dateTickerFlow(): Flow<LocalDate> = merge(
        currentDateState,
        flow {
            while (true) {
                val zone = ZoneId.systemDefault()
                val today = LocalDate.now(zone)
                emit(today)
                val nextMidnight = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val waitMs = (nextMidnight - System.currentTimeMillis()).coerceAtLeast(1_000L)
                delay(waitMs)
            }
        }
    ).distinctUntilChanged()

    fun getActiveBudgetFlow(): Flow<BudgetEntity?> {
        return InMemoryDatabase.budgets.map { list -> list.find { it.id == "ACTIVE_PERIOD" } }
    }

    suspend fun insertBudget(budget: BudgetEntity) {
        InMemoryDatabase.insertBudget(budget)
    }

    fun setCategoryBudgets(startDate: Long, endDate: Long, limits: Map<String, Double>) =
        InMemoryDatabase.setPeriodCategoryBudgets(startDate, endDate, limits)

    fun getDailyAllowanceFlow(): Flow<DailyBudgetInfo> {
        val budgetFlow = getActiveBudgetFlow()
        val transactionsFlow = InMemoryDatabase.transactions

        return combine(budgetFlow, transactionsFlow, dateTickerFlow()) { budget, transactions, currentDay ->
            if (budget == null) {
                return@combine DailyBudgetInfo(
                    totalMonthlyBudget = 0.0,
                    totalSpentThisMonth = 0.0,
                    monthlyRemaining = 0.0,
                    dailyAllowance = 0.0,
                    dailyRemaining = 0.0,
                    daysLeft = 0,
                    startDate = 0L,
                    endDate = 0L
                )
            }

            val zone = ZoneId.systemDefault()
            val today = currentDay
            val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
            val startLocal = Instant.ofEpochMilli(budget.startDate).atZone(zone).toLocalDate()
            val periodStartMillis = startLocal.atStartOfDay(zone).toInstant().toEpochMilli()
            val endLocal = Instant.ofEpochMilli(budget.endDate).atZone(zone).toLocalDate()
            val endExclusive = endLocal.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            
            // Filter non-transfer, non-excluded expenses within the custom budget period
            val periodExpenses = transactions.filter {
                it.toAccountId == null && 
                !it.isExcludedFromDailyBudget && 
                !it.isBalanceAdjustment &&
                (it.amount > 0 || it.isReimbursement) &&
                it.timestamp >= periodStartMillis &&
                it.timestamp < endExclusive
            }

            val tomorrowStart = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

            val todayEntries = periodExpenses.filter { it.timestamp >= todayStart && it.timestamp < tomorrowStart }
            val pastExpensesSum = periodExpenses.filter { it.timestamp < todayStart }.sumOf { it.amount }
            val pastNonReimbursementExpenses = periodExpenses.filter { !it.isReimbursement && it.timestamp < todayStart }.sumOf { it.amount }
            val todayExpensesSum = todayEntries.filterNot { it.isReimbursement }.sumOf { it.amount }
            val todayReimbursements = -todayEntries.filter { it.isReimbursement }.sumOf { it.amount }
            
            val totalSpent = pastExpensesSum + todayExpensesSum - todayReimbursements
            val remainingBudget = (budget.totalBudgetAmount - totalSpent).coerceAtLeast(0.0)
            val periodRemainingBeforeSpendingToday =
                (budget.totalBudgetAmount - pastExpensesSum + todayReimbursements).coerceAtLeast(0.0)

            val totalDaysInPeriod = (ChronoUnit.DAYS.between(startLocal, endLocal) + 1).coerceAtLeast(1).toDouble()
            val daysLeft = (ChronoUnit.DAYS.between(today, endLocal) + 1).coerceAtLeast(1).toInt()
            val pastDaysCount = ChronoUnit.DAYS.between(startLocal, today)
                .coerceIn(0L, totalDaysInPeriod.toLong()).toInt()

            val standardBaseDaily = if (totalDaysInPeriod > 0) budget.totalBudgetAmount / totalDaysInPeriod else 0.0
            // The next-day rollover mode spreads each receipt from its recorded day to period end.
            val reimbursementDailyShare = if (today in startLocal..endLocal) {
                periodExpenses.sumOf { transaction ->
                    if (transaction.isReimbursement && transaction.timestamp < tomorrowStart) {
                        val receivedOn = Instant.ofEpochMilli(transaction.timestamp)
                            .atZone(zone).toLocalDate()
                        -transaction.amount / (ChronoUnit.DAYS.between(receivedOn, endLocal) + 1)
                    } else {
                        0.0
                    }
                }
            } else {
                0.0
            }

            // Exact Buckwheat Rollover Engine (cumulative multi-day rollover + period remaining safety cap)
            val cumulativePastLeftover = (pastDaysCount * standardBaseDaily) - pastNonReimbursementExpenses
            val distributeDailyPreview = (periodRemainingBeforeSpendingToday / daysLeft).coerceAtLeast(0.0)
            val addToTodayDailyPreview = (if (cumulativePastLeftover >= 0.0) {
                standardBaseDaily + cumulativePastLeftover + reimbursementDailyShare
            } else {
                // Already overspent earlier in the period: distribute actual remaining pool evenly
                distributeDailyPreview
            }).coerceIn(0.0, periodRemainingBeforeSpendingToday)

            val dailyAllowanceToday = when (budget.rolloverMode) {
                RolloverMode.DISTRIBUTE_EVENLY -> distributeDailyPreview
                RolloverMode.ADD_TO_NEXT_DAY -> addToTodayDailyPreview
            }
            val dailyRemaining = dailyAllowanceToday - todayExpensesSum

            // Buckwheat Recalculation for following days if today is overspent or for baseline
            val futureDays = (daysLeft - 1).coerceAtLeast(1)
            val remainingAfterToday = remainingBudget
            val newDailyBudget = if (daysLeft > 1) remainingAfterToday / futureDays else remainingAfterToday
            val baseTomorrow = standardBaseDaily + if (daysLeft > 1) reimbursementDailyShare else 0.0
            val addToNextDaysPreview = if (daysLeft > 1 && remainingAfterToday < futureDays * baseTomorrow) {
                newDailyBudget
            } else {
                baseTomorrow
            }

            val tomorrowAllowance = when {
                dailyRemaining < 0.0 -> newDailyBudget
                budget.rolloverMode == RolloverMode.ADD_TO_NEXT_DAY -> addToNextDaysPreview
                else -> if (daysLeft > 1) (periodRemainingBeforeSpendingToday - todayExpensesSum).coerceAtLeast(0.0) / daysLeft else dailyAllowanceToday
            }

            val incomeForecast = com.example.vibefinance.util.PeriodIncomeForecaster.estimate(
                budget.startDate, budget.endDate, transactions, today)

            val budgetCategoryMap = budget.categoryBudgetsMap()
            val categoryProgressList = if (budgetCategoryMap.isEmpty()) {
                emptyList()
            } else {
                budgetCategoryMap.mapNotNull { (symbolName, allocatedBudget) ->
                    val symbol = runCatching { com.example.vibefinance.data.entity.ExpenseSymbol.valueOf(symbolName) }.getOrNull()
                        ?: return@mapNotNull null
                    if (allocatedBudget <= 0.0) return@mapNotNull null

                    val spentInPeriod = periodExpenses.filter { tx ->
                        com.example.vibefinance.data.entity.ExpenseIcon.matchExpenseSymbol(tx.category, tx.customIcon) == symbol
                    }.sumOf { it.amount }

                    val remaining = allocatedBudget - spentInPeriod
                    val ratio = if (allocatedBudget > 0.0) (spentInPeriod / allocatedBudget).toFloat() else 0f

                    CategoryBudgetProgress(
                        symbol = symbol,
                        budgetAmount = allocatedBudget,
                        spentAmount = spentInPeriod,
                        remainingAmount = remaining,
                        progressRatio = ratio.coerceAtLeast(0f),
                        isOverspent = spentInPeriod > allocatedBudget
                    )
                }.sortedByDescending { it.budgetAmount }
            }

            DailyBudgetInfo(
                totalMonthlyBudget = budget.totalBudgetAmount,
                totalSpentThisMonth = totalSpent,
                monthlyRemaining = remainingBudget,
                dailyAllowance = dailyAllowanceToday,
                dailyRemaining = dailyRemaining,
                daysLeft = daysLeft,
                startDate = budget.startDate,
                endDate = budget.endDate,
                rolloverMode = budget.rolloverMode,
                newDailyBudget = newDailyBudget,
                tomorrowAllowance = tomorrowAllowance,
                estimatedIncome = incomeForecast?.amount,
                incomeEstimatePeriods = incomeForecast?.periodsUsed ?: 0,
                incomeEstimatePartialHistory = incomeForecast?.partialHistory ?: false,
                categoryBudgets = categoryProgressList,
                reimbursementDailyShare = reimbursementDailyShare,
                cumulativePastLeftover = cumulativePastLeftover,
                distributeDailyPreview = distributeDailyPreview,
                addToTodayDailyPreview = addToTodayDailyPreview,
                addToNextDaysPreview = addToNextDaysPreview
            )
        }
    }
}

data class CategoryBudgetProgress(
    val symbol: com.example.vibefinance.data.entity.ExpenseSymbol,
    val budgetAmount: Double,
    val spentAmount: Double,
    val remainingAmount: Double,
    val progressRatio: Float,
    val isOverspent: Boolean
)

data class DailyBudgetInfo(
    val totalMonthlyBudget: Double,
    val totalSpentThisMonth: Double,
    val monthlyRemaining: Double,
    val dailyAllowance: Double,
    val dailyRemaining: Double,
    val daysLeft: Int,
    val startDate: Long,
    val endDate: Long,
    val rolloverMode: com.example.vibefinance.data.entity.RolloverMode = com.example.vibefinance.data.entity.RolloverMode.DISTRIBUTE_EVENLY,
    val newDailyBudget: Double = 0.0,
    val tomorrowAllowance: Double = 0.0,
    val estimatedIncome: Double? = null,
    val incomeEstimatePeriods: Int = 0,
    val incomeEstimatePartialHistory: Boolean = false,
    val categoryBudgets: List<CategoryBudgetProgress> = emptyList(),
    val reimbursementDailyShare: Double = 0.0,
    val cumulativePastLeftover: Double = 0.0,
    val distributeDailyPreview: Double? = null,
    val addToTodayDailyPreview: Double? = null,
    val addToNextDaysPreview: Double? = null
) {
    val periodRemainingBeforeSpendingToday: Double
        get() = totalMonthlyBudget - totalSpentThisMonth + (dailyAllowance - dailyRemaining)

    fun reimbursementIncreaseToday(amount: Double, remainingDays: Int): Double {
        if (rolloverMode == RolloverMode.ADD_TO_NEXT_DAY) return amount / remainingDays
        val pool = periodRemainingBeforeSpendingToday
        return ((pool + amount).coerceAtLeast(0.0) - pool.coerceAtLeast(0.0)) / remainingDays
    }
}
