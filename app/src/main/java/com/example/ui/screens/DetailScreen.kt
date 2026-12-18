package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.ExpenseUiState
import com.example.ui.components.BudgetProgressBar
import com.example.ui.components.BalanceTrendChart
import com.example.ui.components.FinanceGlyph
import com.example.ui.components.MonthStrip
import com.example.ui.components.HeroAmount
import com.example.ui.components.CalmCard
import com.example.ui.components.SwipeableTransactionRow
import com.example.ui.theme.CategoryIcons
import com.example.ui.theme.LocalFinanceColors
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import kotlin.math.max
import kotlin.math.roundToInt

sealed class DetailTarget {
    data class Category(val categoryId: Long) : DetailTarget()
    data class Account(val accountId: Long) : DetailTarget()
}

@Composable
fun DetailScreen(
    target: DetailTarget,
    state: ExpenseUiState,
    onBack: () -> Unit,
    onSelectMonth: (Long) -> Unit,
    onRecordForCategory: (CategoryEntity) -> Unit,
    onRecordForAccount: (AccountEntity, String) -> Unit,
    onEditCategory: (CategoryEntity) -> Unit,
    onEditAccount: (AccountEntity) -> Unit,
    onOpenBudgets: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    var showMonths by remember { mutableStateOf(false) }

    val currency = state.preferences.currencyCode
    val financeColors = LocalFinanceColors.current
    val monthStart = state.selectedMonthEpochDay
    val monthEnd = DateUtils.endOfBillingMonthEpochDay(monthStart, state.preferences.monthStartDay)

    val category = (target as? DetailTarget.Category)?.let { t ->
        state.categories.firstOrNull { it.id == t.categoryId }
    }
    val accountWithBalance = (target as? DetailTarget.Account)?.let { t ->
        state.accounts.firstOrNull { it.account.id == t.accountId }
    }

    val titleName = category?.name ?: accountWithBalance?.account?.name ?: "Details"
    val iconKey = category?.iconKey ?: accountWithBalance?.account?.iconKey ?: "other"
    val accentColor = CategoryIcons.colorFor(
        category?.colorHex ?: accountWithBalance?.account?.colorHex ?: 0xFF0F5C5C
    )

    val scopedTransactions = remember(state.selectedMonthTransactions, target) {
        state.selectedMonthTransactions.filter { item ->
            val tx = item.transaction
            when (target) {
                is DetailTarget.Category -> tx.categoryId == target.categoryId
                is DetailTarget.Account -> tx.accountId == target.accountId || tx.toAccountId == target.accountId
            }
        }
    }

    val monthSeries = remember(state.categoryMonthAmounts, state.accountMonthAmounts, state.availableMonths, target) {
        state.availableMonths.map { mStart ->
            val total = when (target) {
                is DetailTarget.Category -> state.categoryMonthAmounts[mStart to target.categoryId]
                is DetailTarget.Account -> state.accountMonthAmounts[mStart to target.accountId]
            } ?: 0.0
            DateUtils.formatMonthShort(mStart) to total
        }
    }

    val accountBalances = remember(accountWithBalance, state.monthlyTrend, state.accountMonthNet) {
        val account = accountWithBalance?.account
        if (account == null) emptyList() else {
            var balance = accountWithBalance?.balance ?: 0.0
            state.monthlyTrend.asReversed().map { point ->
                val current = balance
                val delta = state.accountMonthNet[point.monthStartEpochDay to account.id] ?: 0.0
                balance -= delta
                current
            }.asReversed()
        }
    }
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            FinanceGlyph(iconKey, titleName, Modifier.size(34.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = titleName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { showMonths = true }) {
                                Icon(Icons.Rounded.CalendarToday, "Select month",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = {
                                category?.let(onEditCategory)
                                accountWithBalance?.account?.let(onEditAccount)
                            }) {
                                Icon(Icons.Rounded.Edit, "Edit $titleName",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }

            item { MonthStrip(state.availableMonths, state.selectedMonthEpochDay, onSelectMonth) }

            // Hero stat + 6-month bar chart
            item {
                val heroLabel = when {
                    accountWithBalance != null -> "Current balance"
                    category?.type == TransactionType.INCOME -> "Income this month"
                    else -> "Expense this month"
                }
                val heroAmount = when {
                    accountWithBalance != null -> accountBalances.getOrNull(state.monthlyTrend.indexOfFirst { it.monthStartEpochDay == monthStart }) ?: accountWithBalance.balance
                    else -> scopedTransactions.sumOf { it.transaction.amount }
                }

                Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = heroLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HeroAmount(heroAmount, currency)
                        val previousIndex = state.monthlyTrend.indexOfFirst { it.monthStartEpochDay == monthStart } - 1
                        val previous = if (accountWithBalance != null) accountBalances.getOrNull(previousIndex)
                            else monthSeries.getOrNull(previousIndex)?.second
                        if (previous != null && previous > 0.0) {
                            val change = heroAmount - previous
                            Text(
                                "${if (change >= 0) "▲" else "▼"} ${CurrencyFormatter.format(kotlin.math.abs(change), currency)} · ${"%.2f".format(kotlin.math.abs(change / previous) * 100)}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (category?.type == TransactionType.EXPENSE) financeColors.overspend else financeColors.income
                            )
                        }

                        if (accountWithBalance != null && accountBalances.isNotEmpty()) {
                            BalanceTrendChart(state.monthlyTrend, accountBalances, monthStart)
                        } else {
                        val barColor = MaterialTheme.colorScheme.onSurface
                        val barBottomColor = MaterialTheme.colorScheme.surface.copy(alpha = .35f)
                        val mutedBarColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        val maxMonthVal = max(1.0, monthSeries.maxOfOrNull { it.second } ?: 1.0)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                            ) {
                                val count = monthSeries.size.coerceAtLeast(1)
                                val slotW = size.width / count
                                val barW = (slotW * 0.48f).coerceAtMost(30.dp.toPx())
                                monthSeries.forEachIndexed { idx, (_, value) ->
                                    val ratio = (value / maxMonthVal).toFloat().coerceIn(0f, 1f)
                                    val h = max(6.dp.toPx(), size.height * 0.9f * ratio)
                                    val left = idx * slotW + (slotW - barW) / 2f
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                (if (idx == monthSeries.lastIndex) barColor else mutedBarColor).copy(alpha = .8f),
                                                barBottomColor
                                            )
                                        ),
                                        topLeft = Offset(left, size.height - h),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                monthSeries.forEach { (lbl, _) ->
                                    Text(
                                        text = lbl,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        }
                    }
            }

            // Action button(s) matching video
            item {
                if (category != null) {
                    Surface(
                        onClick = { onRecordForCategory(category) },
                        shape = RoundedCornerShape(32.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (category.type == TransactionType.INCOME) "Record Income" else "Record Expense",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                } else if (accountWithBalance != null) {
                    CalmCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            listOf(
                                Triple("Income", TransactionType.INCOME, Icons.Rounded.Add),
                                Triple("Expense", TransactionType.EXPENSE, Icons.Rounded.Remove),
                                Triple("Transfer", TransactionType.TRANSFER, Icons.Rounded.NorthEast)
                            ).forEach { (label, type, icon) ->
                                Column(
                                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                                        .clickable { onRecordForAccount(accountWithBalance.account, type) }
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface)
                                    Text(label, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // Stat grid (matching 2x2 cards in video)
            item {
                val monthTotal = scopedTransactions.sumOf { it.transaction.amount }
                val avgTx = if (scopedTransactions.isNotEmpty()) monthTotal / scopedTransactions.size else 0.0
                val largestTx = scopedTransactions.maxOfOrNull { it.transaction.amount } ?: 0.0
                val pctOfTotal = when {
                    category?.type == TransactionType.EXPENSE && state.monthSpent > 0 ->
                        ((monthTotal / state.monthSpent) * 100).roundToInt()
                    category?.type == TransactionType.INCOME && state.monthIncome > 0 ->
                        ((monthTotal / state.monthIncome) * 100).roundToInt()
                    else -> null
                }
                val avgPerMonth = monthSeries.map { it.second }.filter { it > 0 }.let {
                    if (it.isNotEmpty()) it.average() else 0.0
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DetailStatCard(
                            label = if (pctOfTotal != null) "Of monthly total" else "Entries this month",
                            value = if (pctOfTotal != null) "$pctOfTotal%" else "${scopedTransactions.size}",
                            modifier = Modifier.weight(1f)
                        )
                        DetailStatCard(
                            label = "Avg. per month",
                            value = CurrencyFormatter.formatCompact(avgPerMonth, currency),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DetailStatCard(
                            label = "Average entry",
                            value = CurrencyFormatter.formatCompact(avgTx, currency),
                            modifier = Modifier.weight(1f)
                        )
                        DetailStatCard(
                            label = "Largest entry",
                            value = CurrencyFormatter.formatCompact(largestTx, currency),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Budget card for expense category
            if (category?.type == TransactionType.EXPENSE) {
                item {
                    val spent = scopedTransactions.sumOf { it.transaction.amount }
                    val budget = category.monthlyBudget
                    CalmCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onOpenBudgets
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (budget != null) {
                                        "${CurrencyFormatter.format(spent, currency)} of ${CurrencyFormatter.format(budget, currency)}"
                                    } else {
                                        "No monthly budget set"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                TextButton(onClick = onOpenBudgets) {
                                    Text(if (budget != null) "Edit" else "Set Budget")
                                }
                            }
                            if (budget != null && budget > 0.0) {
                                val ratio = (spent / budget).toFloat()
                                BudgetProgressBar(ratio = ratio, heightDp = 10)
                                Text(
                                    text = when {
                                        ratio >= 1f -> "${category.name} is over budget by ${CurrencyFormatter.format(spent - budget, currency)}"
                                        ratio >= 0.8f -> "${(ratio * 100).roundToInt()}% used — approaching limit"
                                        else -> "${CurrencyFormatter.format(budget - spent, currency)} remaining"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = when {
                                        ratio >= 1f -> financeColors.overspend
                                        ratio >= 0.8f -> financeColors.warning
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Transactions in this category/account
            item {
                Text(
                    text = "Transactions (${scopedTransactions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (scopedTransactions.isEmpty()) {
                item {
                    CalmCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No entries recorded in this month.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(scopedTransactions, key = { it.transaction.id }) { item ->
                    SwipeableTransactionRow(
                        item = item,
                        currencyCode = currency,
                        onTap = { onEditTransaction(item.transaction) },
                        onDelete = { onDeleteTransaction(item.transaction) }
                    )
                }
            }
        }
    }
    if (showMonths) {
        AlertDialog(
            onDismissRequest = { showMonths = false },
            title = { Text("Select month") },
            text = {
                LazyColumn {
                    items(state.availableMonths.asReversed()) { month ->
                        TextButton(onClick = { onSelectMonth(month); showMonths = false }) {
                            Text(DateUtils.formatMonthYear(month))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMonths = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun DetailStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    CalmCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
