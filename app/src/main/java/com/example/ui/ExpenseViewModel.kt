package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountEntity
import com.example.data.local.AppDatabase
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.local.DebtDirection
import com.example.data.local.DebtAccounting
import com.example.data.local.DebtEntity
import com.example.data.local.DebtSnapshot
import com.example.data.local.DebtPaymentEntity
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ExpenseRepository
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class TransactionWithCategory(
    val transaction: TransactionEntity,
    val category: CategoryEntity?,
    val account: AccountEntity? = null,
    val toAccount: AccountEntity? = null
)

data class TransactionDayGroup(
    val epochDay: Long,
    val transactions: List<TransactionWithCategory>,
    val net: Double
)

data class AccountWithBalance(
    val account: AccountEntity,
    val balance: Double
)

data class DebtSummary(val debt: DebtEntity, val payments: List<DebtPaymentEntity>) {
    val paid: Double get() = payments.sumOf { it.amount }
    val remaining: Double get() = (debt.amount - paid).coerceAtLeast(0.0)
}

data class IncomeSourceSummary(
    val category: CategoryEntity,
    val amountThisMonth: Double
)

data class ExpenseCategorySummary(
    val category: CategoryEntity,
    val spentThisMonth: Double,
    val budget: Double?,
    val ratio: Float
)

data class DailySpendPoint(
    val epochDay: Long,
    val dayLabel: String,
    val dayNumber: String,
    val amount: Double,
    val isToday: Boolean
)

data class CategoryBudgetItem(
    val category: CategoryEntity,
    val spentThisMonth: Double,
    val budget: Double?,
    val ratio: Float
)

data class CategoryShare(
    val category: CategoryEntity,
    val amount: Double,
    val percentage: Float
)

data class MonthlySpendPoint(
    val monthKey: String,
    val monthLabel: String,
    val monthStartEpochDay: Long,
    val spent: Double,
    val income: Double
)

data class ExpensiveDayHighlight(
    val epochDay: Long,
    val formattedDate: String,
    val amount: Double
)

enum class HistoryDateFilter(val label: String) {
    ALL("All time"),
    TODAY("Today"),
    THIS_WEEK("This week"),
    THIS_MONTH("This month"),
    CUSTOM("Custom")
}

enum class HistoryTypeFilter(val label: String) {
    ALL("All"),
    EXPENSE("Expenses"),
    INCOME("Income")
}

data class HistoryFilterState(
    val searchQuery: String = "",
    val typeFilter: HistoryTypeFilter = HistoryTypeFilter.ALL,
    val selectedCategoryId: Long? = null,
    val dateFilter: HistoryDateFilter = HistoryDateFilter.ALL,
    val customStartEpochDay: Long? = null,
    val customEndEpochDay: Long? = null
)

data class ExpenseUiState(
    val isLoading: Boolean = true,
    val preferences: UserPreferences = UserPreferences(),
    val selectedMonthEpochDay: Long = DateUtils.startOfMonthEpochDay(),
    val availableMonths: List<Long> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val incomeCategories: List<CategoryEntity> = emptyList(),
    val accounts: List<AccountWithBalance> = emptyList(),
    val debts: List<DebtSummary> = emptyList(),
    val incomeSources: List<IncomeSourceSummary> = emptyList(),
    val expenseSummaries: List<ExpenseCategorySummary> = emptyList(),
    val totalAccountsBalance: Double = 0.0,
    val allTransactions: List<TransactionWithCategory> = emptyList(),
    val selectedMonthTransactions: List<TransactionWithCategory> = emptyList(),
    val selectedMonthDays: List<TransactionDayGroup> = emptyList(),
    val categoryMonthAmounts: Map<Pair<Long, Long>, Double> = emptyMap(),
    val accountMonthAmounts: Map<Pair<Long, Long>, Double> = emptyMap(),
    val accountMonthNet: Map<Pair<Long, Long>, Double> = emptyMap(),
    val monthIncome: Double = 0.0,
    val monthSpent: Double = 0.0,
    val balanceRemainingThisMonth: Double = 0.0,
    val spentToday: Double = 0.0,
    val spentThisWeek: Double = 0.0,
    val spentThisMonth: Double = 0.0,
    val last7Days: List<DailySpendPoint> = emptyList(),
    val recentTransactions: List<TransactionWithCategory> = emptyList(),
    val categoryBudgets: List<CategoryBudgetItem> = emptyList(),
    val categoryBreakdown: List<CategoryShare> = emptyList(),
    val incomeBreakdown: List<CategoryShare> = emptyList(),
    val monthlyTrend: List<MonthlySpendPoint> = emptyList(),
    val monthlyBalances: List<Double> = emptyList(),
    val biggestCategory: CategoryShare? = null,
    val mostExpensiveDay: ExpensiveDayHighlight? = null,
    val insightsTips: List<String> = emptyList(),
    val historyFilter: HistoryFilterState = HistoryFilterState(),
    val filteredHistory: List<TransactionWithCategory> = emptyList(),
    val hasSampleTransactions: Boolean = false
)

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val prefsRepo = UserPreferencesRepository(application)
    private val repository = ExpenseRepository(
        categoryDao = database.categoryDao(),
        accountDao = database.accountDao(),
        transactionDao = database.transactionDao(),
        debtDao = database.debtDao(),
        prefsRepo = prefsRepo
    )

    private val historyFilterFlow = MutableStateFlow(HistoryFilterState())
    private val selectedMonthFlow = MutableStateFlow<Long?>(null)
    private var lastDeletedTransaction: TransactionEntity? = null

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    private val dashboardState: StateFlow<ExpenseUiState> = combine(
        repository.categoriesFlow,
        repository.accountsFlow,
        repository.transactionsFlow,
        repository.preferencesFlow,
        combine(selectedMonthFlow, repository.debtsFlow, repository.debtPaymentsFlow) { month, debts, payments ->
            Triple(month, debts, payments)
        }
    ) { categories, accounts, transactions, prefs, (selectedMonth, debts, payments) ->
        buildUiState(categories, accounts, transactions, prefs, selectedMonth, debts, payments)
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExpenseUiState()
    )

    val uiState: StateFlow<ExpenseUiState> = combine(dashboardState, historyFilterFlow) { state, filter ->
        if (state.isLoading) state
        else state.copy(historyFilter = filter, filteredHistory = filterHistory(state, filter))
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExpenseUiState()
    )

    private fun buildUiState(
        categories: List<CategoryEntity>,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        prefs: UserPreferences,
        selectedMonthOverride: Long?,
        debts: List<DebtEntity>,
        payments: List<DebtPaymentEntity>
    ): ExpenseUiState {
        val catMap = categories.associateBy { it.id }
        val acctMap = accounts.associateBy { it.id }
        val defaultAccountId = accounts.firstOrNull()?.id
        val debtMap = debts.associateBy { it.id }
        // Debt movements are shown in account history. Only paid purchases count as spending.
        val debtRows = debts.mapNotNull { debt ->
            if (!debt.recordInitialMovement || debt.direction == DebtDirection.PAYABLE) return@mapNotNull null
            val incoming = debt.direction == DebtDirection.BORROWED
            TransactionEntity(id = DebtAccounting.openingRowId(debt.id), amount = debt.amount,
                type = if (incoming) TransactionType.DEBT_IN else TransactionType.DEBT_OUT,
                categoryId = 0, accountId = debt.accountId,
                note = (if (incoming) "Borrowed from " else "Lent to ") + debt.person,
                dateEpochDay = debt.dateEpochDay, createdAtMillis = 0L)
        }
        val repaymentRows = payments.mapNotNull { payment ->
            val debt = debtMap[payment.debtId] ?: return@mapNotNull null
            val purchase = debt.direction == DebtDirection.PAYABLE
            val category = if (purchase) debt.categoryId?.takeIf { catMap[it]?.type == TransactionType.EXPENSE }
                ?: categories.firstOrNull { it.type == TransactionType.EXPENSE }?.id ?: return@mapNotNull null
                else 0L
            val type = if (purchase) TransactionType.EXPENSE else if (debt.direction == DebtDirection.LENT)
                TransactionType.DEBT_IN else TransactionType.DEBT_OUT
            val title = if (purchase) listOf(debt.person, debt.note).filter { it.isNotBlank() }.joinToString(" · ")
                else "Loan repayment · " + debt.person
            TransactionEntity(id = DebtAccounting.paymentRowId(payment.id), amount = payment.amount, type = type,
                categoryId = category, accountId = payment.accountId,
                note = title,
                dateEpochDay = payment.dateEpochDay, createdAtMillis = 0L)
        }
        val reportTransactions = (transactions + debtRows + repaymentRows)
            .sortedWith(compareByDescending<TransactionEntity> { it.dateEpochDay }.thenByDescending { it.createdAtMillis })

        val enriched = reportTransactions.map { tx ->
            TransactionWithCategory(
                transaction = tx,
                category = catMap[tx.categoryId],
                account = tx.accountId?.let { acctMap[it] },
                toAccount = tx.toAccountId?.let { acctMap[it] }
            )
        }

        val today = DateUtils.todayEpochDay()
        val cycleStartDay = prefs.monthStartDay
        val currentMonthStart = DateUtils.startOfBillingMonthEpochDay(today, cycleStartDay)
        val selectedMonthEpochDay = selectedMonthOverride?.let {
            DateUtils.startOfBillingMonthEpochDay(it, cycleStartDay)
        } ?: currentMonthStart
        val availableMonths = (11 downTo 0).map { monthsAgo ->
            DateUtils.addBillingMonths(currentMonthStart, -monthsAgo, cycleStartDay)
        }

        val weekStart = DateUtils.startOfWeekEpochDay(today)
        val monthStart = DateUtils.startOfBillingMonthEpochDay(selectedMonthEpochDay, cycleStartDay)
        val monthEnd = DateUtils.endOfBillingMonthEpochDay(monthStart, cycleStartDay)

        val monthTx = reportTransactions.filter { it.dateEpochDay in monthStart..monthEnd }
        val monthIncome = monthTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val monthSpent = monthTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val balanceRemaining = monthIncome - monthSpent

        val spentToday = reportTransactions
            .filter { it.type == TransactionType.EXPENSE && it.dateEpochDay == today }
            .sumOf { it.amount }

        val spentThisWeek = reportTransactions
            .filter { it.type == TransactionType.EXPENSE && it.dateEpochDay in weekStart..today }
            .sumOf { it.amount }

        // Accumulate balances once, regardless of the number of accounts.
        val balances = accounts.associate { it.id to it.initialBalance }.toMutableMap()
        transactions.forEach { tx ->
            val source = tx.accountId ?: defaultAccountId
            fun adjust(id: Long?, delta: Double) {
                if (id != null) balances[id]?.let { balances[id] = it + delta }
            }
            when (tx.type) {
                TransactionType.INCOME -> adjust(source, tx.amount)
                TransactionType.EXPENSE -> adjust(source, -tx.amount)
                TransactionType.TRANSFER -> {
                    adjust(source, -tx.amount)
                    adjust(tx.toAccountId, tx.amount)
                }
            }
        }
        val paymentsByDebt = payments.groupBy { it.debtId }
        val debtSummaries = debts.map { DebtSummary(it, paymentsByDebt[it.id].orEmpty()) }
        data class DebtMovement(val accountId: Long, val day: Long, val delta: Double)
        val debtMovements = buildList {
            debtSummaries.forEach { summary ->
                val debt = summary.debt
                val initial = DebtAccounting.initialAccountDelta(debt.direction, debt.amount, debt.recordInitialMovement)
                if (initial != 0.0) add(DebtMovement(debt.accountId, debt.dateEpochDay, initial))
                summary.payments.forEach {
                    add(DebtMovement(it.accountId, it.dateEpochDay, DebtAccounting.repaymentAccountDelta(debt.direction, it.amount)))
                }
            }
        }
        debtMovements.forEach { movement ->
            balances[movement.accountId]?.let { balances[movement.accountId] = it + movement.delta }
        }
        val accountsWithBalance = accounts.map { AccountWithBalance(it, balances.getValue(it.id)) }
        val totalAccountsBalance = accountsWithBalance.sumOf { it.balance }

        // Last 7 days bar points
        val dailyExpenses = reportTransactions.asSequence()
            .filter { it.type == TransactionType.EXPENSE && it.dateEpochDay in (today - 6)..today }
            .groupingBy { it.dateEpochDay }.fold(0.0) { total, tx -> total + tx.amount }
        val last7Days = (6 downTo 0).map { daysAgo ->
            val day = DateUtils.addDays(today, -daysAgo)
            val total = dailyExpenses[day] ?: 0.0
            DailySpendPoint(
                epochDay = day,
                dayLabel = if (daysAgo == 0) "Today" else DateUtils.formatShortDayLabel(day),
                dayNumber = DateUtils.formatDayNumber(day),
                amount = total,
                isToday = daysAgo == 0
            )
        }

        val expenseCats = categories.filter { it.type == TransactionType.EXPENSE }
        val incomeCats = categories.filter { it.type == TransactionType.INCOME }

        val monthIncomeByCat = monthTx
            .filter { it.type == TransactionType.INCOME }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val incomeSources = incomeCats.map { cat ->
            IncomeSourceSummary(
                category = cat,
                amountThisMonth = monthIncomeByCat[cat.id] ?: 0.0
            )
        }

        val monthExpensesByCat = monthTx
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val expenseSummaries = expenseCats.map { cat ->
            val spent = monthExpensesByCat[cat.id] ?: 0.0
            val budget = cat.monthlyBudget
            val ratio = if (budget != null && budget > 0.0) (spent / budget).toFloat() else 0f
            ExpenseCategorySummary(
                category = cat,
                spentThisMonth = spent,
                budget = budget,
                ratio = ratio
            )
        }

        val categoryBudgets = expenseSummaries.map {
            CategoryBudgetItem(
                category = it.category,
                spentThisMonth = it.spentThisMonth,
                budget = it.budget,
                ratio = it.ratio
            )
        }.sortedWith(compareByDescending<CategoryBudgetItem> { it.budget != null }.thenByDescending { it.ratio })

        val categoryBreakdown = monthExpensesByCat.entries
            .mapNotNull { (catId, amount) ->
                val cat = catMap[catId] ?: return@mapNotNull null
                val pct = if (monthSpent > 0.0) ((amount / monthSpent) * 100.0).toFloat() else 0f
                CategoryShare(cat, amount, pct)
            }
            .sortedByDescending { it.amount }

        val incomeBreakdown = monthIncomeByCat.entries
            .mapNotNull { (catId, amount) ->
                val cat = catMap[catId] ?: return@mapNotNull null
                val pct = if (monthIncome > 0.0) ((amount / monthIncome) * 100.0).toFloat() else 0f
                CategoryShare(cat, amount, pct)
            }
            .sortedByDescending { it.amount }

        val trendStarts = (11 downTo 0).map {
            DateUtils.addBillingMonths(currentMonthStart, -it, cycleStartDay)
        }.toLongArray()
        val trendSpent = DoubleArray(trendStarts.size)
        val trendIncome = DoubleArray(trendStarts.size)
        val categoryMonthAmounts = mutableMapOf<Pair<Long, Long>, Double>()
        val accountMonthAmounts = mutableMapOf<Pair<Long, Long>, Double>()
        val accountMonthNet = mutableMapOf<Pair<Long, Long>, Double>()
        val trendEnd = DateUtils.endOfBillingMonthEpochDay(currentMonthStart, cycleStartDay)
        reportTransactions.forEach { tx ->
            if (tx.dateEpochDay in trendStarts.first()..trendEnd) {
                val found = trendStarts.binarySearch(tx.dateEpochDay)
                val index = if (found >= 0) found else -found - 2
                val start = trendStarts[index]
                fun add(target: MutableMap<Pair<Long, Long>, Double>, id: Long?, amount: Double) {
                    if (id == null) return
                    val key = start to id
                    target[key] = (target[key] ?: 0.0) + amount
                }
                if (tx.type != TransactionType.DEBT_IN && tx.type != TransactionType.DEBT_OUT)
                    add(categoryMonthAmounts, tx.categoryId, tx.amount)
                val source = (tx.accountId ?: defaultAccountId)?.takeIf { it in acctMap }
                when (tx.type) {
                    TransactionType.EXPENSE -> {
                        trendSpent[index] += tx.amount
                        add(accountMonthAmounts, source, tx.amount)
                        if (tx.id >= 0) add(accountMonthNet, source, -tx.amount)
                    }
                    TransactionType.INCOME -> {
                        trendIncome[index] += tx.amount
                        add(accountMonthAmounts, source, tx.amount)
                        add(accountMonthNet, source, tx.amount)
                    }
                    TransactionType.TRANSFER -> {
                        add(accountMonthNet, source, -tx.amount)
                        add(accountMonthNet, tx.toAccountId?.takeIf { it in acctMap }, tx.amount)
                    }
                    TransactionType.DEBT_IN, TransactionType.DEBT_OUT -> add(accountMonthAmounts, tx.accountId, tx.amount)
                }
            }
        }
        debtMovements.forEach { movement ->
            if (movement.accountId in acctMap && movement.day in trendStarts.first()..trendEnd) {
                val found = trendStarts.binarySearch(movement.day)
                val start = trendStarts[if (found >= 0) found else -found - 2]
                val key = start to movement.accountId
                accountMonthNet[key] = (accountMonthNet[key] ?: 0.0) + movement.delta
            }
        }
        val monthlyTrend = trendStarts.mapIndexed { index, refStart ->
            val mKey = DateUtils.yearMonthKey(refStart)
            val mLabel = DateUtils.formatMonthShort(refStart)
            MonthlySpendPoint(
                monthKey = mKey,
                monthLabel = mLabel,
                monthStartEpochDay = refStart,
                spent = trendSpent[index],
                income = trendIncome[index]
            )
        }

        // Reconstruct month-end balances from actual account movements, including debts.
        val futureNet = transactions.asSequence().filter { it.dateEpochDay > trendEnd }.sumOf { tx ->
            val sourceExists = (tx.accountId ?: defaultAccountId)?.let { it in acctMap } == true
            val destinationExists = tx.toAccountId?.let { it in acctMap } == true
            when (tx.type) {
                TransactionType.INCOME -> if (sourceExists) tx.amount else 0.0
                TransactionType.EXPENSE -> if (sourceExists) -tx.amount else 0.0
                TransactionType.TRANSFER -> (if (destinationExists) tx.amount else 0.0) -
                    (if (sourceExists) tx.amount else 0.0)
                else -> 0.0
            }
        } + debtMovements.filter { it.day > trendEnd && it.accountId in acctMap }.sumOf { it.delta }
        val netByMonth = accountMonthNet.entries.groupBy { it.key.first }
            .mapValues { (_, entries) -> entries.sumOf { it.value } }
        var runningBalance = totalAccountsBalance - futureNet
        val monthlyBalances = monthlyTrend.asReversed().map { point ->
            val endBalance = runningBalance
            runningBalance -= netByMonth[point.monthStartEpochDay] ?: 0.0
            endBalance
        }.asReversed()

        val biggestCategory = categoryBreakdown.firstOrNull()

        val mostExpensiveDayEntry = monthTx
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.dateEpochDay }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .maxByOrNull { it.value }

        val mostExpensiveDay = mostExpensiveDayEntry?.let { (day, amt) ->
            ExpensiveDayHighlight(
                epochDay = day,
                formattedDate = DateUtils.formatTransactionDate(day),
                amount = amt
            )
        }

        val tips = buildPlainLanguageTips(
            transactions = reportTransactions,
            catMap = catMap,
            weekStart = weekStart,
            today = today,
            monthSpent = monthSpent,
            overallBudget = prefs.overallMonthlyBudget,
            categoryBudgets = categoryBudgets,
            mostExpensiveDay = mostExpensiveDay,
            currencyCode = prefs.currencyCode
        )

        val selectedMonthTransactions = enriched.filter { it.transaction.dateEpochDay in monthStart..monthEnd }
        // The DAO already returns newest dates first, so groupBy retains display order.
        val selectedMonthDays = selectedMonthTransactions.groupBy { it.transaction.dateEpochDay }.map { (day, entries) ->
            TransactionDayGroup(day, entries, entries.sumOf {
                when (it.transaction.type) {
                    TransactionType.INCOME, TransactionType.DEBT_IN -> it.transaction.amount
                    TransactionType.EXPENSE, TransactionType.DEBT_OUT -> -it.transaction.amount
                    else -> 0.0
                }
            })
        }
        return ExpenseUiState(
            isLoading = false,
            preferences = prefs,
            selectedMonthEpochDay = monthStart,
            availableMonths = availableMonths,
            categories = categories,
            expenseCategories = expenseCats,
            incomeCategories = incomeCats,
            accounts = accountsWithBalance,
            debts = debtSummaries,
            incomeSources = incomeSources,
            expenseSummaries = expenseSummaries,
            totalAccountsBalance = totalAccountsBalance,
            allTransactions = enriched,
            selectedMonthTransactions = selectedMonthTransactions,
            selectedMonthDays = selectedMonthDays,
            categoryMonthAmounts = categoryMonthAmounts,
            accountMonthAmounts = accountMonthAmounts,
            accountMonthNet = accountMonthNet,
            monthIncome = monthIncome,
            monthSpent = monthSpent,
            balanceRemainingThisMonth = balanceRemaining,
            spentToday = spentToday,
            spentThisWeek = spentThisWeek,
            spentThisMonth = monthSpent,
            last7Days = last7Days,
            recentTransactions = enriched.take(15),
            categoryBudgets = categoryBudgets,
            categoryBreakdown = categoryBreakdown,
            incomeBreakdown = incomeBreakdown,
            monthlyTrend = monthlyTrend,
            monthlyBalances = monthlyBalances,
            biggestCategory = biggestCategory,
            mostExpensiveDay = mostExpensiveDay,
            insightsTips = tips,
            filteredHistory = enriched,
            hasSampleTransactions = transactions.any { it.isSample }
        )
    }

    private fun filterHistory(state: ExpenseUiState, filter: HistoryFilterState): List<TransactionWithCategory> {
        if (filter == HistoryFilterState()) return state.allTransactions
        val today = DateUtils.todayEpochDay()
        val weekStart = DateUtils.startOfWeekEpochDay(today)
        val monthStart = state.selectedMonthEpochDay
        val monthEnd = DateUtils.endOfBillingMonthEpochDay(monthStart, state.preferences.monthStartDay)
        val query = filter.searchQuery.trim()
        return state.allTransactions.filter { item ->
            val tx = item.transaction
            val catName = item.category?.name.orEmpty()
            val acctName = item.account?.name.orEmpty()
            val matchesSearch = query.isEmpty() ||
                tx.note.contains(query, ignoreCase = true) ||
                catName.contains(query, ignoreCase = true) ||
                acctName.contains(query, ignoreCase = true) ||
                tx.amount.toString().contains(query)

            val matchesType = when (filter.typeFilter) {
                HistoryTypeFilter.ALL -> true
                HistoryTypeFilter.EXPENSE -> tx.type == TransactionType.EXPENSE
                HistoryTypeFilter.INCOME -> tx.type == TransactionType.INCOME
            }

            val matchesCategory = filter.selectedCategoryId == null || tx.categoryId == filter.selectedCategoryId

            val matchesDate = when (filter.dateFilter) {
                HistoryDateFilter.ALL -> true
                HistoryDateFilter.TODAY -> tx.dateEpochDay == today
                HistoryDateFilter.THIS_WEEK -> tx.dateEpochDay in weekStart..today
                HistoryDateFilter.THIS_MONTH -> tx.dateEpochDay in monthStart..monthEnd
                HistoryDateFilter.CUSTOM -> {
                    val start = filter.customStartEpochDay ?: Long.MIN_VALUE
                    val end = filter.customEndEpochDay ?: Long.MAX_VALUE
                    tx.dateEpochDay in start..end
                }
            }

            matchesSearch && matchesType && matchesCategory && matchesDate
        }
    }

    private fun buildPlainLanguageTips(
        transactions: List<TransactionEntity>,
        catMap: Map<Long, CategoryEntity>,
        weekStart: Long,
        today: Long,
        monthSpent: Double,
        overallBudget: Double,
        categoryBudgets: List<CategoryBudgetItem>,
        mostExpensiveDay: ExpensiveDayHighlight?,
        currencyCode: String
    ): List<String> {
        val tips = mutableListOf<String>()
        val weekExpenses = transactions.filter {
            it.type == TransactionType.EXPENSE && it.dateEpochDay in weekStart..today
        }
        val weekTotal = weekExpenses.sumOf { it.amount }
        if (weekTotal > 0.0) {
            val topWeekEntry = weekExpenses.groupBy { it.categoryId }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
                .maxByOrNull { it.value }
            val topCat = topWeekEntry?.key?.let { catMap[it] }
            if (topWeekEntry != null && topCat != null) {
                val pct = ((topWeekEntry.value / weekTotal) * 100).roundToInt()
                tips.add("You spent $pct% of your money on ${topCat.name} this week (${CurrencyFormatter.format(topWeekEntry.value, currencyCode)}).")
            }
        }

        val nearOrOver = categoryBudgets.firstOrNull { it.budget != null && it.ratio >= 0.8f }
        if (nearOrOver != null && nearOrOver.budget != null) {
            val pct = (nearOrOver.ratio * 100).roundToInt()
            if (nearOrOver.ratio >= 1f) {
                val over = nearOrOver.spentThisMonth - nearOrOver.budget
                tips.add("${nearOrOver.category.name} is over budget by ${CurrencyFormatter.format(over, currencyCode)} ($pct% used).")
            } else {
                val left = nearOrOver.budget - nearOrOver.spentThisMonth
                tips.add("${nearOrOver.category.name} reached $pct% of its budget — ${CurrencyFormatter.format(left, currencyCode)} left this month.")
            }
        } else if (overallBudget > 0.0 && monthSpent > 0.0) {
            val left = overallBudget - monthSpent
            if (left >= 0) {
                tips.add("You're on track with ${CurrencyFormatter.format(left, currencyCode)} remaining in your monthly budget.")
            } else {
                tips.add("Monthly spending exceeded your overall budget by ${CurrencyFormatter.format(-left, currencyCode)}.")
            }
        }

        if (mostExpensiveDay != null && mostExpensiveDay.amount > 0.0) {
            tips.add("Your priciest day this month was ${mostExpensiveDay.formattedDate} at ${CurrencyFormatter.format(mostExpensiveDay.amount, currencyCode)}.")
        }

        if (tips.isEmpty()) {
            tips.add("Drag an account onto an expense or tap + to log transactions in seconds.")
        }
        return tips
    }

    fun selectMonth(monthStartEpochDay: Long) {
        selectedMonthFlow.value = monthStartEpochDay
    }

    fun saveTransaction(
        existing: TransactionEntity?,
        amount: Double,
        type: String,
        categoryId: Long,
        accountId: Long?,
        toAccountId: Long? = null,
        note: String,
        dateEpochDay: Long,
        timeMinutes: Int? = null,
        subcategory: String = existing?.subcategory ?: "",
        onSaved: ((TransactionEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val entity = if (existing != null) {
                existing.copy(
                    amount = amount,
                    type = type,
                    categoryId = categoryId,
                    accountId = accountId,
                    toAccountId = toAccountId,
                    note = note.trim(),
                      subcategory = subcategory.trim(),
                    dateEpochDay = dateEpochDay,
                    timeMinutes = timeMinutes ?: existing.timeMinutes,
                    isSample = false
                )
            } else {
                TransactionEntity(
                    amount = amount,
                    type = type,
                    categoryId = categoryId,
                    accountId = accountId,
                    toAccountId = toAccountId,
                    note = note.trim(),
                      subcategory = subcategory.trim(),
                    dateEpochDay = dateEpochDay,
                    timeMinutes = timeMinutes ?: if (dateEpochDay == DateUtils.todayEpochDay()) DateUtils.currentTimeMinutes() else null,
                    createdAtMillis = System.currentTimeMillis(),
                    isSample = false
                )
            }
            val saved = repository.addOrUpdateTransaction(entity)
            onSaved?.invoke(saved)
        }
    }

    fun addDebt(person: String, direction: String, amount: Double, accountId: Long, day: Long, note: String,
        recordInitialMovement: Boolean, categoryId: Long?,
        onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(runCatching {
                repository.addDebt(DebtEntity(person = person, direction = direction, amount = amount,
                    accountId = accountId, dateEpochDay = day, note = note, recordInitialMovement = recordInitialMovement,
                    categoryId = categoryId))
            }.getOrDefault(false))
        }
    }

    fun payDebt(debtId: Long, amount: Double, accountId: Long, day: Long, incomeCategoryId: Long?, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(runCatching {
                repository.payDebt(DebtPaymentEntity(debtId = debtId, amount = amount,
                    accountId = accountId, dateEpochDay = day, incomeCategoryId = incomeCategoryId))
            }.getOrDefault(false))
        }
    }

    fun deleteDebt(debt: DebtEntity) {
        viewModelScope.launch { repository.deleteDebt(debt) }
    }

    fun removeDebtWithSnapshot(id: Long, onResult: (DebtSnapshot?) -> Unit) {
        viewModelScope.launch { onResult(runCatching { repository.removeDebtWithSnapshot(id) }.getOrNull()) }
    }

    fun restoreDebt(snapshot: DebtSnapshot, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(runCatching { repository.restoreDebt(snapshot); true }.getOrDefault(false)) }
    }

    fun deleteDebtPayment(payment: DebtPaymentEntity) {
        viewModelScope.launch { repository.deleteDebtPayment(payment) }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        lastDeletedTransaction = transaction
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    fun undoDeleteTransaction() {
        val toRestore = lastDeletedTransaction ?: return
        lastDeletedTransaction = null
        viewModelScope.launch {
            repository.restoreTransaction(toRestore)
        }
    }

    fun restoreTransaction(transaction: TransactionEntity) {
        viewModelScope.launch { repository.restoreTransaction(transaction) }
    }

    fun reduceTransaction(transaction: TransactionEntity, amount: Double, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(runCatching { repository.reduceTransaction(transaction, amount) }.getOrDefault(false)) }
    }

    fun recordAssistantEntry(amount: Double, category: CategoryEntity, account: AccountEntity, onResult: (TransactionEntity?) -> Unit) {
        viewModelScope.launch {
            val saved = runCatching {
                val entry = TransactionEntity(amount = amount, type = category.type, categoryId = category.id,
                    accountId = account.id, note = category.name, dateEpochDay = DateUtils.todayEpochDay(),
                    timeMinutes = DateUtils.currentTimeMinutes())
                repository.insertAssistantEntry(entry)
            }.getOrNull()
            onResult(saved)
        }
    }

    fun recordAccountAdjustment(amount: Double, category: CategoryEntity, account: AccountEntity, onResult: (TransactionEntity?) -> Unit) {
        viewModelScope.launch {
            val saved = runCatching {
                repository.insertAssistantEntry(TransactionEntity(amount = amount, type = category.type,
                    categoryId = category.id, accountId = account.id, note = "Balance adjustment",
                    dateEpochDay = DateUtils.todayEpochDay(), timeMinutes = DateUtils.currentTimeMinutes()))
            }.getOrNull()
            onResult(saved)
        }
    }

    fun reassignAssistantTransaction(transaction: TransactionEntity, accountId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(runCatching {
                repository.addOrUpdateTransaction(transaction.copy(accountId = accountId))
                true
            }.getOrDefault(false))
        }
    }

    fun removeAssistantEntry(transaction: TransactionEntity, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(runCatching { repository.removeAssistantEntry(transaction) }.getOrDefault(false)) }
    }

    fun undoReduction(transaction: TransactionEntity, amount: Double, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(runCatching { repository.undoReduction(transaction, amount) }.getOrDefault(false)) }
    }

    fun saveCategory(
        existing: CategoryEntity?,
        name: String,
        iconKey: String,
        colorHex: Long,
        type: String,
        monthlyBudget: Double?
    ) {
        viewModelScope.launch {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@launch
            val entity = if (existing != null) {
                existing.copy(
                    name = trimmed,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    monthlyBudget = monthlyBudget?.takeIf { it > 0.0 }
                )
            } else {
                CategoryEntity(
                    name = trimmed,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    monthlyBudget = monthlyBudget?.takeIf { it > 0.0 },
                    type = type,
                    isDefault = false,
                    sortOrder = 99
                )
            }
            repository.addOrUpdateCategory(entity)
        }
    }

    fun deleteCategory(category: CategoryEntity, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val deleted = repository.deleteCategorySafely(category)
            onResult(deleted)
        }
    }

    fun saveAccount(
        existing: AccountEntity?,
        name: String,
        iconKey: String,
        colorHex: Long,
        initialBalance: Double
    ) {
        viewModelScope.launch {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@launch
            val entity = if (existing != null) {
                existing.copy(
                    name = trimmed,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    initialBalance = initialBalance
                )
            } else {
                AccountEntity(
                    name = trimmed,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    initialBalance = initialBalance,
                    sortOrder = 99
                )
            }
            repository.addOrUpdateAccount(entity)
        }
    }

    fun deleteAccount(account: AccountEntity, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val deleted = repository.deleteAccountSafely(account)
            onResult(deleted)
        }
    }

    fun updateOverallBudget(amount: Double) {
        viewModelScope.launch {
            repository.setOverallMonthlyBudget(amount)
        }
    }

    fun updateCategoryBudget(category: CategoryEntity, budget: Double?) {
        viewModelScope.launch {
            repository.updateCategoryBudget(category, budget)
        }
    }

    fun setCurrencyCode(code: String) {
        viewModelScope.launch {
            repository.setCurrencyCode(code)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setMonthStartDay(day: Int) {
        viewModelScope.launch {
            repository.setMonthStartDay(day)
            selectedMonthFlow.value = null
        }
    }

    fun clearSampleData() {
        viewModelScope.launch {
            repository.clearSampleData()
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllData()
        }
    }

    fun generateCsv(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val csv = repository.buildCsvExport()
            onReady(csv)
        }
    }

    fun updateHistorySearch(query: String) {
        historyFilterFlow.value = historyFilterFlow.value.copy(searchQuery = query)
    }

    fun updateHistoryType(type: HistoryTypeFilter) {
        historyFilterFlow.value = historyFilterFlow.value.copy(typeFilter = type)
    }

    fun updateHistoryCategory(categoryId: Long?) {
        historyFilterFlow.value = historyFilterFlow.value.copy(selectedCategoryId = categoryId)
    }

    fun updateHistoryDateFilter(dateFilter: HistoryDateFilter, customStart: Long? = null, customEnd: Long? = null) {
        historyFilterFlow.value = historyFilterFlow.value.copy(
            dateFilter = dateFilter,
            customStartEpochDay = customStart ?: historyFilterFlow.value.customStartEpochDay,
            customEndEpochDay = customEnd ?: historyFilterFlow.value.customEndEpochDay
        )
    }
}
