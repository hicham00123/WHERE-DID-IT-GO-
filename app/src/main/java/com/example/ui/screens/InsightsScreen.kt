package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.ExpenseUiState
import com.example.ui.components.BudgetProgressBar
import com.example.ui.components.AnalyticsOverview
import com.example.ui.components.CashFlowSummary
import com.example.ui.components.CategorySpendingRow
import com.example.ui.components.MonthStrip
import com.example.ui.components.CalmCard
import com.example.ui.components.SwipeableTransactionRow
import com.example.ui.theme.CategoryIcons
import com.example.ui.theme.LocalFinanceColors
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun InsightsScreen(
    state: ExpenseUiState,
    onSelectMonth: (Long) -> Unit,
    onQuickAddClick: () -> Unit,
    onOpenSearchHistory: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenCategoryDetail: (CategoryEntity) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = state.preferences.currencyCode
    val financeColors = LocalFinanceColors.current
    var categoryTabIndex by remember { mutableIntStateOf(0) } // 0 = Spending by Category, 1 = Budget


    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar matching video: Analytics + (+ | Search) pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Analytics",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = financeColors.circleTileBg,
                        border = BorderStroke(1.dp, financeColors.cardBorder.copy(alpha = 0.6f))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onQuickAddClick) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Quick add",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Reporting month", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MonthStrip(state.availableMonths, state.selectedMonthEpochDay, onSelectMonth)
                }
            }
            item {
                AnalyticsOverview(
                    points = state.monthlyTrend,
                    balances = state.monthlyBalances,
                    selectedMonth = state.selectedMonthEpochDay,
                    currency = currency,
                    onSelectMonth = onSelectMonth
                )
            }
            item {
                CashFlowSummary(state.monthIncome, state.monthSpent, currency)
            }
            val today = DateUtils.todayEpochDay()
            val cycleStart = DateUtils.startOfBillingMonthEpochDay(today, state.preferences.monthStartDay)
            if (state.selectedMonthEpochDay == cycleStart) {
                item {
                    BudgetPaceCard(
                        budget = state.preferences.overallMonthlyBudget,
                        spent = state.monthSpent,
                        start = cycleStart,
                        end = DateUtils.endOfBillingMonthEpochDay(cycleStart, state.preferences.monthStartDay),
                        today = today,
                        currency = currency,
                        onOpenBudgets = onOpenBudgets
                    )
                }
            }

            // Expense Category card with segmented toggle: Spending by Category | Budget
            item {
                CalmCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Expense category",
                                style = MaterialTheme.typography.titleLarge
                            )
                            TextButton(onClick = onOpenBudgets) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Budgets")
                            }
                        }

                        // Segmented toggle matching video
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp)
                            ) {
                                SegmentedPillTab(
                                    label = "Spending by Category",
                                    selected = categoryTabIndex == 0,
                                    onClick = { categoryTabIndex = 0 },
                                    modifier = Modifier.weight(1f)
                                )
                                SegmentedPillTab(
                                    label = "Budget",
                                    selected = categoryTabIndex == 1,
                                    onClick = { categoryTabIndex = 1 },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (categoryTabIndex == 0) {
                            if (state.categoryBreakdown.isEmpty()) {
                                Text("No expenses this month", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                state.categoryBreakdown.forEach { share ->
                                    CategorySpendingRow(share, currency) { onOpenCategoryDetail(share.category) }
                                }
                            }
                        } else {
                            val budgeted = state.categoryBudgets.filter { it.budget != null }
                            if (budgeted.isEmpty()) {
                                Text(
                                    text = "No category budgets set yet. Tap Budgets to configure limits.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    budgeted.forEach { item ->
                                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(item.category.name, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = "${(item.ratio * 100).roundToInt()}% • ${CurrencyFormatter.format(item.spentThisMonth, currency)} / ${CurrencyFormatter.format(item.budget ?: 0.0, currency)}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = when {
                                                        item.ratio >= 1f -> financeColors.overspend
                                                        item.ratio >= 0.8f -> financeColors.warning
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                            BudgetProgressBar(ratio = item.ratio)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Income Sources breakdown card (matching video)
            if (state.incomeBreakdown.isNotEmpty()) {
                item {
                    CalmCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Income sources",
                                style = MaterialTheme.typography.titleLarge
                            )
                            state.incomeBreakdown.forEach { share ->
                                val color = CategoryIcons.colorFor(share.category.colorHex)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${share.percentage.roundToInt()}% • ${share.category.name}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = CurrencyFormatter.format(share.amount, currency),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = financeColors.income
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth((share.percentage / 100f).coerceIn(0f, 1f))
                                                .clip(RoundedCornerShape(50))
                                                .background(color)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Grouped Daily Transactions Ledger (matching video)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Month Activity",
                        style = MaterialTheme.typography.titleLarge
                    )
                    TextButton(onClick = onOpenSearchHistory) {
                        Text("Search & filter")
                    }
                }
            }

            state.selectedMonthDays.forEach { (epochDay, dayItems, dayNet) ->
                item(key = "header_$epochDay") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = DateUtils.formatTransactionDate(epochDay),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CurrencyFormatter.format(dayNet, currency, showSign = dayNet > 0, isIncome = dayNet > 0),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(dayItems, key = { "analytics_${it.transaction.id}" }) { item ->
                    SwipeableTransactionRow(
                        item = item,
                        currencyCode = currency,
                        onTap = { onEditTransaction(item.transaction) },
                        onDelete = { onDeleteTransaction(item.transaction) }
                    )
                }
            }
            // Biggest Category & Priciest Day highlights
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val biggest = state.biggestCategory
                    CalmCard(
                        modifier = Modifier.weight(1f),
                        onClick = biggest?.let { { onOpenCategoryDetail(it.category) } }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val badgeColor = biggest?.let { CategoryIcons.colorFor(it.category.colorHex) }
                                    ?: MaterialTheme.colorScheme.primary
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = biggest?.let { CategoryIcons.iconFor(it.category.iconKey) }
                                            ?: Icons.Rounded.TrendingUp,
                                        contentDescription = null,
                                        tint = badgeColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Biggest Category",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = biggest?.category?.name ?: "No spending",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (biggest != null) {
                                    "${CurrencyFormatter.format(biggest.amount, currency)} (${biggest.percentage.roundToInt()}%)"
                                } else {
                                    "—"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    val topDay = state.mostExpensiveDay
                    CalmCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(financeColors.overspend.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarToday,
                                        contentDescription = null,
                                        tint = financeColors.overspend,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Priciest Day",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = topDay?.formattedDate ?: "No spending",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (topDay != null) {
                                    CurrencyFormatter.format(topDay.amount, currency)
                                } else {
                                    "—"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = financeColors.overspend
                            )
                        }
                    }
                }
            }

            // Money Radar plain-language tips
            item {
                CalmCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Money Radar",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        state.insightsTips.forEach { tip ->
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

        }
    }
}

@Composable
private fun SegmentedPillTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier.height(48.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
