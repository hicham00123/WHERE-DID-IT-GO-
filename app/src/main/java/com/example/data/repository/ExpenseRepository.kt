package com.example.data.repository

import com.example.data.local.AccountDao
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryDao
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.local.DebtDao
import com.example.data.local.DebtEntity
import com.example.data.local.DebtSnapshot
import com.example.data.local.DebtPaymentEntity
import com.example.data.local.DebtDirection
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ExpenseRepository(
    private val categoryDao: CategoryDao,
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao,
    private val debtDao: DebtDao,
    private val prefsRepo: UserPreferencesRepository
) {
    private val initMutex = Mutex()

    val categoriesFlow: Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()
    val accountsFlow: Flow<List<AccountEntity>> = accountDao.observeAllAccounts()
    val transactionsFlow: Flow<List<TransactionEntity>> = transactionDao.observeAllTransactions()
    val preferencesFlow: Flow<UserPreferences> = prefsRepo.preferencesFlow
    val debtsFlow = debtDao.observeDebts()
    val debtPaymentsFlow = debtDao.observePayments()

    suspend fun addDebt(debt: DebtEntity): Boolean {
        if (debt.person.isBlank() || !debt.amount.isFinite() || debt.amount <= 0 ||
            debt.direction !in setOf(DebtDirection.LENT, DebtDirection.BORROWED, DebtDirection.PAYABLE) ||
            accountDao.getAllAccountsOnce().none { it.id == debt.accountId }) return false
        if (debt.direction == DebtDirection.PAYABLE &&
            categoryDao.getAllCategoriesOnce().none { it.id == debt.categoryId && it.type == TransactionType.EXPENSE }) return false
        if (debt.categoryId != null && categoryDao.getAllCategoriesOnce()
                .none { it.id == debt.categoryId && it.type == TransactionType.EXPENSE }) return false
        debtDao.insertDebt(debt.copy(person = debt.person.trim(), note = debt.note.trim()))
        return true
    }

    suspend fun payDebt(payment: DebtPaymentEntity): Boolean {
        if (accountDao.getAllAccountsOnce().none { it.id == payment.accountId }) return false
        if (payment.incomeCategoryId != null && categoryDao.getAllCategoriesOnce()
                .none { it.id == payment.incomeCategoryId && it.type == TransactionType.INCOME }) return false
        return debtDao.recordPayment(payment)
    }

    suspend fun deleteDebt(debt: DebtEntity) = debtDao.deleteDebt(debt)
    suspend fun removeDebtWithSnapshot(id: Long) = debtDao.removeWithSnapshot(id)
    suspend fun restoreDebt(snapshot: DebtSnapshot) = debtDao.restoreSnapshot(snapshot)
    suspend fun deleteDebtPayment(payment: DebtPaymentEntity) = debtDao.deletePayment(payment)

    suspend fun ensureInitialized() {
        initMutex.withLock {
            val prefs = prefsRepo.getSnapshot()
            val existingCategories = categoryDao.getAllCategoriesOnce()
            val existingAccounts = accountDao.getAllAccountsOnce()

            if (!prefs.hasSeededInitialData && existingCategories.isEmpty()) {
                seedDefaultData()
            } else {
                if (existingCategories.isEmpty()) {
                    categoryDao.insertAll(defaultCategories())
                }
                if (existingAccounts.isEmpty()) {
                    accountDao.insertAll(defaultAccounts())
                }
            }
        }
    }

    private suspend fun seedDefaultData() {
        val insertedCatIds = categoryDao.insertAll(defaultCategories())
        val insertedAcctIds = accountDao.insertAll(defaultAccounts())

        val categories = categoryDao.getAllCategoriesOnce()
        val accounts = accountDao.getAllAccountsOnce()
        val catByName = categories.associateBy { it.name }
        val acctByName = accounts.associateBy { it.name }

        val today = DateUtils.todayEpochDay()
        val startOfMonth = DateUtils.startOfMonthEpochDay(today)
        val prevMonth1 = DateUtils.addMonths(startOfMonth, -1)
        val prevMonth2 = DateUtils.addMonths(startOfMonth, -2)
        val prevMonth3 = DateUtils.addMonths(startOfMonth, -3)

        fun catId(name: String): Long = catByName[name]?.id ?: insertedCatIds.first()
        fun acctId(name: String): Long = acctByName[name]?.id ?: insertedAcctIds.first()
        fun monthDay(offsetFromToday: Int): Long = DateUtils.addDays(today, offsetFromToday)

        val now = System.currentTimeMillis()
        val sampleTransactions = buildList {
            // Current month income
            add(
                TransactionEntity(
                    amount = 9200.0,
                    type = TransactionType.INCOME,
                    categoryId = catId("Salary"),
                    accountId = acctId("Bank Card"),
                    note = "Monthly salary",
                    dateEpochDay = startOfMonth,
                    createdAtMillis = now - 86_400_000L * 10,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 1650.0,
                    type = TransactionType.INCOME,
                    categoryId = catId("Freelance"),
                    accountId = acctId("Savings"),
                    note = "UI design sprint",
                    dateEpochDay = maxOf(startOfMonth, DateUtils.addDays(today, -4)),
                    createdAtMillis = now - 86_400_000L * 4,
                    isSample = true
                )
            )

            // Last 7 days expenses
            add(
                TransactionEntity(
                    amount = 28.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Coffee/Snacks"),
                    accountId = acctId("Cash"),
                    note = "Morning flat white",
                    dateEpochDay = today,
                    createdAtMillis = now - 3_600_000L * 2,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 85.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Food"),
                    accountId = acctId("Bank Card"),
                    note = "Quick lunch bowl",
                    dateEpochDay = today,
                    createdAtMillis = now - 3_600_000L * 4,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 42.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Transport"),
                    accountId = acctId("Cash"),
                    note = "Tram & cab ride",
                    dateEpochDay = monthDay(-1),
                    createdAtMillis = now - 86_400_000L * 1,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 340.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Groceries"),
                    accountId = acctId("Bank Card"),
                    note = "Fresh produce & dairy",
                    dateEpochDay = monthDay(-1),
                    createdAtMillis = now - 86_400_000L * 1 - 10_000L,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 45.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Coffee/Snacks"),
                    accountId = acctId("Cash"),
                    note = "Iced latte & croissant",
                    dateEpochDay = monthDay(-2),
                    createdAtMillis = now - 86_400_000L * 2,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 190.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Entertainment"),
                    accountId = acctId("Bank Card"),
                    note = "Cinema tickets",
                    dateEpochDay = monthDay(-2),
                    createdAtMillis = now - 86_400_000L * 2 - 10_000L,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 65.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Coffee/Snacks"),
                    accountId = acctId("Cash"),
                    note = "Afternoon matcha",
                    dateEpochDay = monthDay(-3),
                    createdAtMillis = now - 86_400_000L * 3,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 520.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Shopping"),
                    accountId = acctId("Bank Card"),
                    note = "Running shoes",
                    dateEpochDay = monthDay(-4),
                    createdAtMillis = now - 86_400_000L * 4,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 140.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Food"),
                    accountId = acctId("Bank Card"),
                    note = "Dinner with friends",
                    dateEpochDay = monthDay(-5),
                    createdAtMillis = now - 86_400_000L * 5,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 55.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Coffee/Snacks"),
                    accountId = acctId("Cash"),
                    note = "Pastry & espresso",
                    dateEpochDay = monthDay(-5),
                    createdAtMillis = now - 86_400_000L * 5 - 10_000L,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 210.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Health"),
                    accountId = acctId("Bank Card"),
                    note = "Pharmacy vitamins",
                    dateEpochDay = monthDay(-6),
                    createdAtMillis = now - 86_400_000L * 6,
                    isSample = true
                )
            )

            // Earlier this month
            val earlierDay1 = maxOf(startOfMonth, DateUtils.addDays(today, -8))
            val earlierDay2 = maxOf(startOfMonth, DateUtils.addDays(today, -11))
            add(
                TransactionEntity(
                    amount = 980.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Bills"),
                    accountId = acctId("Bank Card"),
                    note = "Internet & electricity",
                    dateEpochDay = earlierDay1,
                    createdAtMillis = now - 86_400_000L * 8,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 640.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Groceries"),
                    accountId = acctId("Bank Card"),
                    note = "Weekly market haul",
                    dateEpochDay = earlierDay2,
                    createdAtMillis = now - 86_400_000L * 11,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 180.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Transport"),
                    accountId = acctId("Bank Card"),
                    note = "Fuel top-up",
                    dateEpochDay = earlierDay2,
                    createdAtMillis = now - 86_400_000L * 11 - 10_000L,
                    isSample = true
                )
            )

            // Previous months for Monthly Trend chart
            add(
                TransactionEntity(
                    amount = 9200.0,
                    type = TransactionType.INCOME,
                    categoryId = catId("Salary"),
                    accountId = acctId("Bank Card"),
                    note = "Monthly salary",
                    dateEpochDay = prevMonth1,
                    createdAtMillis = now - 86_400_000L * 35,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 4150.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Bills"),
                    accountId = acctId("Bank Card"),
                    note = "Rent & monthly bills",
                    dateEpochDay = DateUtils.addDays(prevMonth1, 3),
                    createdAtMillis = now - 86_400_000L * 32,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 1120.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Groceries"),
                    accountId = acctId("Bank Card"),
                    note = "Monthly groceries",
                    dateEpochDay = DateUtils.addDays(prevMonth1, 10),
                    createdAtMillis = now - 86_400_000L * 25,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 4890.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Shopping"),
                    accountId = acctId("Bank Card"),
                    note = "Home & essentials",
                    dateEpochDay = DateUtils.addDays(prevMonth2, 5),
                    createdAtMillis = now - 86_400_000L * 60,
                    isSample = true
                )
            )
            add(
                TransactionEntity(
                    amount = 3720.0,
                    type = TransactionType.EXPENSE,
                    categoryId = catId("Food"),
                    accountId = acctId("Bank Card"),
                    note = "Dining & groceries",
                    dateEpochDay = DateUtils.addDays(prevMonth3, 7),
                    createdAtMillis = now - 86_400_000L * 90,
                    isSample = true
                )
            )
        }

        transactionDao.insertAll(sampleTransactions)
        prefsRepo.setOverallMonthlyBudget(6500.0)
        prefsRepo.markSeeded(showBanner = true)
    }

    suspend fun addOrUpdateTransaction(transaction: TransactionEntity): TransactionEntity {
        if (transaction.id == 0L) {
            val id = transactionDao.insertTransaction(transaction)
            return transaction.copy(id = id)
        } else {
            transactionDao.updateTransaction(transaction)
            return transaction
        }
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        transactionDao.deleteTransaction(transaction)
    }

    suspend fun restoreTransaction(transaction: TransactionEntity) {
        transactionDao.insertTransaction(transaction)
    }

    suspend fun insertAssistantEntry(transaction: TransactionEntity): TransactionEntity {
        require(transaction.amount.isFinite() && transaction.amount > 0)
        return transaction.copy(id = transactionDao.insertTransaction(transaction))
    }

    suspend fun removeAssistantEntry(transaction: TransactionEntity): Boolean =
        transactionDao.deleteIfCurrent(transaction.id, transaction.amount) == 1

    suspend fun reduceTransaction(transaction: TransactionEntity, amount: Double): Boolean {
        if (amount <= 0 || amount > transaction.amount + .000001 || transaction.id <= 0) return false
        val remaining = (transaction.amount - amount).coerceAtLeast(0.0)
        return if (remaining < .000001) transactionDao.deleteIfCurrent(transaction.id, transaction.amount) == 1
        else transactionDao.changeAmountIfCurrent(transaction.id, transaction.amount, remaining, false) == 1
    }

    suspend fun undoReduction(transaction: TransactionEntity, amount: Double): Boolean {
        val remaining = (transaction.amount - amount).coerceAtLeast(0.0)
        return if (remaining < .000001) transactionDao.restoreIfMissing(transaction) != -1L
        else transactionDao.changeAmountIfCurrent(transaction.id, remaining, transaction.amount, transaction.isSample) == 1
    }

    suspend fun addOrUpdateCategory(category: CategoryEntity) {
        if (category.id == 0L) {
            categoryDao.insertCategory(category)
        } else {
            categoryDao.updateCategory(category)
        }
    }

    suspend fun deleteCategorySafely(category: CategoryEntity): Boolean {
        val sameType = categoryDao.getAllCategoriesOnce().filter { it.type == category.type }
        if (sameType.size <= 1) return false
        val fallback = sameType.firstOrNull { it.id != category.id && it.name.startsWith("Other") }
            ?: sameType.first { it.id != category.id }
        transactionDao.reassignCategory(category.id, fallback.id)
        debtDao.reassignDebtCategory(category.id, fallback.id)
        debtDao.clearPaymentIncomeCategory(category.id)
        categoryDao.deleteCategory(category)
        return true
    }

    suspend fun addOrUpdateAccount(account: AccountEntity) {
        if (account.id == 0L) {
            accountDao.insertAccount(account)
        } else {
            accountDao.updateAccount(account)
        }
    }

    suspend fun deleteAccountSafely(account: AccountEntity): Boolean {
        val all = accountDao.getAllAccountsOnce()
        if (all.size <= 1) return false
        val fallback = all.first { it.id != account.id }
        transactionDao.reassignFromAccount(account.id, fallback.id)
        transactionDao.reassignToAccount(account.id, fallback.id)
        debtDao.reassignDebtAccount(account.id, fallback.id)
        debtDao.reassignPaymentAccount(account.id, fallback.id)
        accountDao.deleteAccount(account)
        return true
    }

    suspend fun updateCategoryBudget(category: CategoryEntity, budget: Double?) {
        categoryDao.updateCategory(category.copy(monthlyBudget = budget?.takeIf { it > 0.0 }))
    }

    suspend fun clearSampleData() {
        transactionDao.deleteSampleTransactions()
        prefsRepo.dismissSampleBanner()
    }

    suspend fun resetAllData() {
        debtDao.deleteAll()
        transactionDao.deleteAll()
        categoryDao.deleteAll()
        accountDao.deleteAll()
        categoryDao.insertAll(defaultCategoriesWithoutBudgets())
        accountDao.insertAll(defaultAccountsZeroBalance())
        prefsRepo.resetPreferences()
    }

    suspend fun setCurrencyCode(code: String) = prefsRepo.setCurrencyCode(code)

    suspend fun setThemeMode(mode: ThemeMode) = prefsRepo.setThemeMode(mode)

    suspend fun setMonthStartDay(day: Int) = prefsRepo.setMonthStartDay(day)

    suspend fun setOverallMonthlyBudget(amount: Double) = prefsRepo.setOverallMonthlyBudget(amount)

    suspend fun buildCsvExport(): String {
        val categories = categoryDao.getAllCategoriesOnce().associateBy { it.id }
        val accounts = accountDao.getAllAccountsOnce().associateBy { it.id }
        val transactions = transactionDao.getAllTransactionsOnce()
        val prefs = prefsRepo.getSnapshot()
        val sb = StringBuilder()
        sb.appendLine("Date,Type,Category,Account,Amount,Currency,Note")
        transactions.forEach { tx ->
            val date = DateUtils.formatIsoDate(tx.dateEpochDay)
            val catName = escapeCsv(categories[tx.categoryId]?.name ?: "Other")
            val acctName = escapeCsv(tx.accountId?.let { accounts[it]?.name } ?: "")
            val note = escapeCsv(tx.note)
            sb.appendLine("$date,${tx.type},$catName,$acctName,${tx.amount},${prefs.currencyCode},$note")
        }
        val debts = debtDao.getAllDebtsOnce().associateBy { it.id }
        debts.values.forEach { debt ->
            val date = DateUtils.formatIsoDate(debt.dateEpochDay)
            val category = escapeCsv(debt.categoryId?.let { categories[it]?.name } ?: "")
            val account = escapeCsv(if (debt.direction == DebtDirection.PAYABLE || !debt.recordInitialMovement) ""
                else accounts[debt.accountId]?.name ?: "")
            val note = escapeCsv(listOf(debt.person, debt.note).filter { it.isNotBlank() }.joinToString(" · "))
            sb.appendLine("$date,DEBT_${debt.direction},$category,$account,${debt.amount},${prefs.currencyCode},$note")
        }
        debtDao.getAllPaymentsOnce().forEach { payment ->
            val debt = debts[payment.debtId] ?: return@forEach
            val date = DateUtils.formatIsoDate(payment.dateEpochDay)
            val category = escapeCsv(payment.incomeCategoryId?.let { categories[it]?.name }
                ?: debt.categoryId?.let { categories[it]?.name } ?: "")
            val account = escapeCsv(accounts[payment.accountId]?.name ?: "")
            val note = escapeCsv(listOf(debt.person, debt.note).filter { it.isNotBlank() }.joinToString(" · "))
            sb.appendLine("$date,DEBT_REPAYMENT,$category,$account,${payment.amount},${prefs.currencyCode},$note")
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val sanitized = value.replace("\"", "\"\"")
        return if (sanitized.contains(",") || sanitized.contains("\"") || sanitized.contains("\n")) {
            "\"$sanitized\""
        } else {
            sanitized
        }
    }

    companion object {
        fun defaultAccounts(): List<AccountEntity> = listOf(
            AccountEntity(name = "Cash", iconKey = "cash", colorHex = 0xFFD49A3A, initialBalance = 650.0, sortOrder = 0),
            AccountEntity(name = "Bank Card", iconKey = "bank", colorHex = 0xFF0F766E, initialBalance = 1850.0, sortOrder = 1),
            AccountEntity(name = "Savings", iconKey = "savings", colorHex = 0xFF3D7A9E, initialBalance = 3200.0, sortOrder = 2)
        )

        fun defaultAccountsZeroBalance(): List<AccountEntity> =
            defaultAccounts().map { it.copy(initialBalance = 0.0) }

        fun defaultCategories(): List<CategoryEntity> = listOf(
            CategoryEntity(name = "Food", iconKey = "food", colorHex = 0xFFE07A5F, monthlyBudget = 1500.0, type = TransactionType.EXPENSE, isDefault = true, sortOrder = 0),
            CategoryEntity(name = "Transport", iconKey = "transport", colorHex = 0xFF3D7A9E, monthlyBudget = 600.0, type = TransactionType.EXPENSE, isDefault = true, sortOrder = 1),
            CategoryEntity(name = "Groceries", iconKey = "groceries", colorHex = 0xFF4D9078, monthlyBudget = 1800.0, type = TransactionType.EXPENSE, isDefault = true, sortOrder = 2),
            CategoryEntity(name = "Bills", iconKey = "bills", colorHex = 0xFF5B6C8F, monthlyBudget = 1200.0, type = TransactionType.EXPENSE, isDefault = true, sortOrder = 3),
            CategoryEntity(name = "Shopping", iconKey = "shopping", colorHex = 0xFFA6638C, monthlyBudget = 800.0, type = TransactionType.EXPENSE, isDefault = true, sortOrder = 4),
            CategoryEntity(name = "Health", iconKey = "health", colorHex = 0xFFD95F76, monthlyBudget = null, type = TransactionType.EXPENSE, isDefault = true, sortOrder = 5),
            CategoryEntity(name = "Entertainment", iconKey = "entertainment", colorHex = 0xFFD49A3A, monthlyBudget = 500.0, type = TransactionType.EXPENSE, isDefault = true, sortOrder = 6),
            CategoryEntity(name = "Coffee/Snacks", iconKey = "coffee", colorHex = 0xFF8C5E3C, monthlyBudget = 350.0, type = TransactionType.EXPENSE, isDefault = true, sortOrder = 7),
            CategoryEntity(name = "Other", iconKey = "other", colorHex = 0xFF6B7B8C, monthlyBudget = null, type = TransactionType.EXPENSE, isDefault = true, sortOrder = 8),
            CategoryEntity(name = "Salary", iconKey = "salary", colorHex = 0xFF1B8A5A, monthlyBudget = null, type = TransactionType.INCOME, isDefault = true, sortOrder = 0),
            CategoryEntity(name = "Freelance", iconKey = "freelance", colorHex = 0xFF0F766E, monthlyBudget = null, type = TransactionType.INCOME, isDefault = true, sortOrder = 1),
            CategoryEntity(name = "Other Income", iconKey = "gift", colorHex = 0xFF2E9E6B, monthlyBudget = null, type = TransactionType.INCOME, isDefault = true, sortOrder = 2)
        )

        fun defaultCategoriesWithoutBudgets(): List<CategoryEntity> =
            defaultCategories().map { it.copy(monthlyBudget = null) }
    }
}
