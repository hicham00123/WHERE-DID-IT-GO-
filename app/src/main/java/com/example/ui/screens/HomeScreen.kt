package com.example.ui.screens

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.ui.AccountWithBalance
import com.example.ui.ExpenseCategorySummary
import com.example.ui.ExpenseUiState
import com.example.ui.IncomeSourceSummary
import com.example.ui.components.BudgetProgressBar
import com.example.ui.components.BalanceOverviewCard
import com.example.ui.components.FinanceGlyph
import com.example.ui.components.CalmCard
import com.example.ui.components.MiniSevenDayBarChart
import com.example.ui.components.SwipeableTransactionRow
import com.example.ui.theme.CategoryIcons
import com.example.ui.theme.LocalFinanceColors
import com.example.util.AssistantLanguage
import com.example.util.FinanceUiText
import com.example.util.VoiceTransactionParser
import java.util.Locale
import kotlin.math.roundToInt

private sealed class DragSource {
    data class FromAccount(val account: AccountEntity) : DragSource()
    data class FromIncome(val category: CategoryEntity) : DragSource()
}

private sealed class DropTargetKey {
    data class ExpenseCategory(val id: Long) : DropTargetKey()
    data class AccountTarget(val id: Long) : DropTargetKey()
}

private data class ActiveDragState(
    val source: DragSource,
    val iconKey: String,
    val colorHex: Long,
    val label: String
)

@Composable
fun HomeScreen(
    state: ExpenseUiState,
    onQuickAddClick: () -> Unit,
    onOpenSearchHistory: () -> Unit,
    onDragAccountToExpense: (AccountEntity, CategoryEntity) -> Unit,
    onDragIncomeToAccount: (CategoryEntity, AccountEntity) -> Unit,
    onDragAccountToAccount: (AccountEntity, AccountEntity) -> Unit,
    onOpenCategoryDetail: (CategoryEntity) -> Unit,
    onOpenAccountDetail: (AccountEntity) -> Unit,
    onAddIncomeCategory: () -> Unit,
    onAddAccount: () -> Unit,
    onAddExpenseCategory: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenDebts: () -> Unit,
    onClearSampleData: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onPuppyAnchorBounds: (String, Rect) -> Unit = { _, _ -> },
    assistantLanguage: AssistantLanguage = AssistantLanguage.ENGLISH,
    modifier: Modifier = Modifier,
) {
    val financeColors = LocalFinanceColors.current
    val currency = state.preferences.currencyCode
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var incomeExpanded by remember { mutableStateOf(true) }
    var accountsExpanded by remember { mutableStateOf(true) }
    var expensesExpanded by remember { mutableStateOf(true) }

    var rootTopLeft by remember { mutableStateOf(Offset.Zero) }
    val targetBounds = remember { mutableStateMapOf<DropTargetKey, Rect>() }
    var activeDrag by remember { mutableStateOf<ActiveDragState?>(null) }
    var dragPosition by remember { mutableStateOf(Offset.Zero) }
    var hoveredTarget by remember { mutableStateOf<DropTargetKey?>(null) }

    fun resolveHoveredTarget(source: DragSource, pointerInRoot: Offset): DropTargetKey? {
        return targetBounds.entries.firstOrNull { (key, rect) ->
            if (!rect.contains(pointerInRoot)) return@firstOrNull false
            when (source) {
                is DragSource.FromAccount -> when (key) {
                    is DropTargetKey.ExpenseCategory -> true
                    is DropTargetKey.AccountTarget -> key.id != source.account.id
                }
                is DragSource.FromIncome -> key is DropTargetKey.AccountTarget
            }
        }?.key
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootTopLeft = coords.boundsInRoot().topLeft
            },
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactPhone = maxWidth < 350.dp
        val circleSize = if (isCompactPhone) 46.dp else 50.dp
        val gridSpacing = if (isCompactPhone) 6.dp else 10.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            userScrollEnabled = activeDrag == null,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Top bar: Large left-aligned month title + compact top-right Add & Voice pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = FinanceUiText.label("Transactions", assistantLanguage),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = if (isCompactPhone) 27.sp else 30.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(FinanceUiText.monthYear(state.selectedMonthEpochDay, assistantLanguage),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge)
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onQuickAddClick,
                                modifier = Modifier.testTag("quick_add_fab")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Quick add transaction",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                BalanceOverviewCard(
                    balance = state.totalAccountsBalance,
                    income = state.monthIncome,
                    expenses = state.monthSpent,
                    trend = state.monthlyTrend,
                    currency = currency,
                    language = assistantLanguage,
                    onOpenAnalytics = onOpenAnalytics
                )
            }

            // SECTION 1: Income sources
            item {
                SectionHeaderRow(
                    title = FinanceUiText.label("Income sources", assistantLanguage),
                    totalText = FinanceUiText.money(state.monthIncome, currency, assistantLanguage),
                    language = assistantLanguage,
                    expanded = incomeExpanded,
                    onToggle = { incomeExpanded = !incomeExpanded }
                )

                AnimatedVisibility(
                    visible = incomeExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val itemsWithAdd: List<IncomeSourceSummary?> =
                        state.incomeSources.map<IncomeSourceSummary, IncomeSourceSummary?> { it } + null
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsWithAdd.chunked(4).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                            ) {
                                for (idx in 0 until 4) {
                                    val entry = rowItems.getOrNull(idx)
                                    if (entry != null) {
                                        val isBeingDragged = (activeDrag?.source as? DragSource.FromIncome)?.category?.id == entry.category.id
                                        DraggableCircleTile(
                                            label = FinanceUiText.category(entry.category.name, entry.category.iconKey, assistantLanguage),
                                            amountText = FinanceUiText.money(entry.amountThisMonth, currency, assistantLanguage),
                                            iconKey = entry.category.iconKey,
                                            color = CategoryIcons.colorFor(entry.category.colorHex),
                                            circleSize = circleSize,
                                            isDragging = isBeingDragged,
                                            isDropHighlighted = false,
                                            progressRatio = null,
                                            onTap = { onOpenCategoryDetail(entry.category) },
                                            onBoundsChanged = { rect -> onPuppyAnchorBounds("category:${entry.category.id}", rect) },
                                            onDragStart = { startInRoot ->
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                activeDrag = ActiveDragState(
                                                    source = DragSource.FromIncome(entry.category),
                                                    iconKey = entry.category.iconKey,
                                                    colorHex = entry.category.colorHex,
                                                    label = entry.category.name
                                                )
                                                dragPosition = startInRoot
                                            },
                                            onDragDelta = { delta ->
                                                activeDrag?.let { current ->
                                                    val next = dragPosition + delta
                                                    dragPosition = next
                                                    val nextHover = resolveHoveredTarget(current.source, next)
                                                    if (nextHover != null && nextHover != hoveredTarget) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    hoveredTarget = nextHover
                                                }
                                            },
                                            onDragFinish = {
                                                val current = activeDrag
                                                val target = hoveredTarget
                                                if (current != null && target is DropTargetKey.AccountTarget) {
                                                    val acct = state.accounts.firstOrNull { it.account.id == target.id }?.account
                                                    if (acct != null) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onDragIncomeToAccount(entry.category, acct)
                                                    }
                                                }
                                                activeDrag = null
                                                hoveredTarget = null
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("income_tile_${entry.category.id}")
                                        )
                                    } else if (idx == rowItems.size - 1 && rowItems.lastOrNull() == null) {
                                        AddCircleTile(
                                            onClick = onAddIncomeCategory,
                                            contentDescription = "Add income source",
                                            circleSize = circleSize,
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 2: Accounts
            item {
                SectionHeaderRow(
                    title = FinanceUiText.label("Accounts", assistantLanguage),
                    totalText = FinanceUiText.money(state.totalAccountsBalance, currency, assistantLanguage),
                    language = assistantLanguage,
                    expanded = accountsExpanded,
                    onToggle = { accountsExpanded = !accountsExpanded }
                )

                AnimatedVisibility(
                    visible = accountsExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val itemsWithAdd: List<AccountWithBalance?> =
                        state.accounts.map<AccountWithBalance, AccountWithBalance?> { it } + null
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsWithAdd.chunked(4).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                            ) {
                                for (idx in 0 until 4) {
                                    val entry = rowItems.getOrNull(idx)
                                    if (entry != null) {
                                        val key = DropTargetKey.AccountTarget(entry.account.id)
                                        val isBeingDragged = (activeDrag?.source as? DragSource.FromAccount)?.account?.id == entry.account.id
                                        val isHighlighted = hoveredTarget == key
                                        DraggableCircleTile(
                                            label = FinanceUiText.category(entry.account.name, entry.account.iconKey, assistantLanguage),
                                            amountText = FinanceUiText.money(entry.balance, currency, assistantLanguage),
                                            iconKey = entry.account.iconKey,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            circleSize = circleSize,
                                            filledCircle = false,
                                            isDragging = isBeingDragged,
                                            isDropHighlighted = isHighlighted,
                                            progressRatio = null,
                                            onTap = { onOpenAccountDetail(entry.account) },
                                            onBoundsChanged = { rect ->
                                                targetBounds[key] = rect
                                                onPuppyAnchorBounds("account:${entry.account.id}", rect)
                                            },
                                            onDragStart = { startInRoot ->
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                activeDrag = ActiveDragState(
                                                    source = DragSource.FromAccount(entry.account),
                                                    iconKey = entry.account.iconKey,
                                                    colorHex = entry.account.colorHex,
                                                    label = entry.account.name
                                                )
                                                dragPosition = startInRoot
                                            },
                                            onDragDelta = { delta ->
                                                activeDrag?.let { current ->
                                                    val next = dragPosition + delta
                                                    dragPosition = next
                                                    val nextHover = resolveHoveredTarget(current.source, next)
                                                    if (nextHover != null && nextHover != hoveredTarget) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    hoveredTarget = nextHover
                                                }
                                            },
                                            onDragFinish = {
                                                val current = activeDrag
                                                val target = hoveredTarget
                                                if (current != null && target != null) {
                                                    when (target) {
                                                        is DropTargetKey.ExpenseCategory -> {
                                                            val cat = state.expenseCategories.firstOrNull { it.id == target.id }
                                                            if (cat != null) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                onDragAccountToExpense(entry.account, cat)
                                                            }
                                                        }
                                                        is DropTargetKey.AccountTarget -> {
                                                            val toAcct = state.accounts.firstOrNull { it.account.id == target.id }?.account
                                                            if (toAcct != null && toAcct.id != entry.account.id) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                onDragAccountToAccount(entry.account, toAcct)
                                                            }
                                                        }
                                                    }
                                                }
                                                activeDrag = null
                                                hoveredTarget = null
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .alpha(if (activeDrag != null && !isBeingDragged && !isHighlighted) .55f else 1f)
                                                .testTag("account_tile_${entry.account.id}")
                                        )
                                    } else if (idx == rowItems.size - 1 && rowItems.lastOrNull() == null) {
                                        AddCircleTile(
                                            onClick = onAddAccount,
                                            contentDescription = "Add account",
                                            circleSize = circleSize,
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 3: Expenses
            item {
                SectionHeaderRow(
                    title = FinanceUiText.label("Expenses", assistantLanguage),
                    totalText = FinanceUiText.money(state.monthSpent, currency, assistantLanguage),
                    language = assistantLanguage,
                    expanded = expensesExpanded,
                    onToggle = { expensesExpanded = !expensesExpanded }
                )

                AnimatedVisibility(
                    visible = expensesExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val itemsWithAdd: List<ExpenseCategorySummary?> =
                        state.expenseSummaries.map<ExpenseCategorySummary, ExpenseCategorySummary?> { it } + null
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsWithAdd.chunked(4).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                            ) {
                                for (idx in 0 until 4) {
                                    val entry = rowItems.getOrNull(idx)
                                    if (entry != null) {
                                        val key = DropTargetKey.ExpenseCategory(entry.category.id)
                                        val isHighlighted = hoveredTarget == key
                                        ExpenseCircleTile(
                                            summary = entry,
                                            monthTotalSpent = state.monthSpent,
                                            currencyCode = currency,
                                            assistantLanguage = assistantLanguage,
                                            circleSize = circleSize,
                                            isDropHighlighted = isHighlighted,
                                            isDragTarget = activeDrag?.source is DragSource.FromAccount,
                                            onTap = { onOpenCategoryDetail(entry.category) },
                                            onBoundsChanged = { rect ->
                                                targetBounds[key] = rect
                                                onPuppyAnchorBounds("category:${entry.category.id}", rect)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("expense_tile_${entry.category.id}")
                                        )
                                    } else if (idx == rowItems.size - 1 && rowItems.lastOrNull() == null) {
                                        AddCircleTile(
                                            onClick = onAddExpenseCategory,
                                            contentDescription = "Add expense category",
                                            circleSize = circleSize,
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                val owed = state.debts.filter { it.debt.direction == com.example.data.local.DebtDirection.LENT }.sumOf { it.remaining }
                val owe = state.debts.filter { it.debt.direction == com.example.data.local.DebtDirection.BORROWED }.sumOf { it.remaining }
                CalmCard(Modifier.fillMaxWidth(), onClick = onOpenDebts) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(44.dp).background(financeColors.circleTileBg, CircleShape),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Handshake, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(FinanceUiText.label("Money owed", assistantLanguage), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(FinanceUiText.label("You owe", assistantLanguage) + " " + FinanceUiText.money(owe, currency, assistantLanguage) + " · " + FinanceUiText.label("Owed to you", assistantLanguage) + " " +
                                FinanceUiText.money(owed, currency, assistantLanguage), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("›", style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }
            // Below the grids: summaries and recent transactions
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniSummaryPill(FinanceUiText.label("Today", assistantLanguage), FinanceUiText.compactMoney(state.spentToday, currency, assistantLanguage), Modifier.weight(1f))
                    MiniSummaryPill(FinanceUiText.label("Week", assistantLanguage), FinanceUiText.compactMoney(state.spentThisWeek, currency, assistantLanguage), Modifier.weight(1f))
                    MiniSummaryPill(
                        FinanceUiText.label("Left", assistantLanguage),
                        FinanceUiText.compactMoney(state.balanceRemainingThisMonth, currency, assistantLanguage),
                        Modifier.weight(1f),
                        valueColor = if (state.balanceRemainingThisMonth < 0) financeColors.overspend else financeColors.income
                    )
                }
            }

            item {
                CalmCard(modifier = Modifier.fillMaxWidth()) {
                    MiniSevenDayBarChart(
                        points = state.last7Days,
                        currencyCode = currency,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            if (state.preferences.overallMonthlyBudget > 0.0) {
                item {
                    val budget = state.preferences.overallMonthlyBudget
                    val ratio = (state.monthSpent / budget).toFloat()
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
                                    text = "Overall Monthly Budget",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${(ratio * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = when {
                                            ratio >= 1f -> financeColors.overspend
                                            ratio >= 0.8f -> financeColors.warning
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Edit budgets",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            BudgetProgressBar(ratio = ratio, heightDp = 9)
                            Text(
                                text = "${FinanceUiText.money(state.monthSpent, currency, assistantLanguage)} / ${FinanceUiText.money(budget, currency, assistantLanguage)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = FinanceUiText.label("Recent Transactions", assistantLanguage),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onOpenSearchHistory) {
                        Text(FinanceUiText.label("Search all", assistantLanguage))
                    }
                }
            }

            items(
                items = state.recentTransactions.take(8),
                key = { it.transaction.id }
            ) { item ->
                SwipeableTransactionRow(
                    item = item,
                    currencyCode = currency,
                    onTap = { onEditTransaction(item.transaction) },
                    onDelete = { onDeleteTransaction(item.transaction) }
                )
            }
        }

        // The picked-up icon keeps its original appearance while moving.
        activeDrag?.let { drag ->
            val badgeSizePx = with(density) { 58.dp.toPx() }

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        val localOffset = dragPosition - rootTopLeft
                        IntOffset(
                            (localOffset.x - badgeSizePx / 2f).roundToInt(),
                            (localOffset.y - badgeSizePx / 2f).roundToInt()
                        )
                    }
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(financeColors.circleTileBg),
                contentAlignment = Alignment.Center
            ) {
                FinanceGlyph(drag.iconKey, drag.label, Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    totalText: String,
    language: AssistantLanguage,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "${FinanceUiText.label("Collapse", language)} $title" else "${FinanceUiText.label("Expand", language)} $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp).clip(CircleShape)
                    .background(LocalFinanceColors.current.circleTileBg).padding(3.dp)
            )
        }

        Text(
            text = totalText,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun DraggableCircleTile(
    label: String,
    amountText: String,
    iconKey: String,
    color: Color,
    circleSize: Dp,
    isDragging: Boolean,
    isDropHighlighted: Boolean,
    progressRatio: Float?,
    onTap: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragFinish: () -> Unit,
    modifier: Modifier = Modifier,
    filledCircle: Boolean = false,
    onBoundsChanged: ((Rect) -> Unit)? = null
) {
    val financeColors = LocalFinanceColors.current
    var tileBounds by remember { mutableStateOf(Rect.Zero) }
    val scale by animateFloatAsState(
        targetValue = when {
            isDropHighlighted -> 1.12f
            isDragging -> 1.06f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "circle_tile_scale"
    )
    val ringColor by animateColorAsState(
        targetValue = if (isDropHighlighted) {
            MaterialTheme.colorScheme.primary
        } else {
            financeColors.cardBorder.copy(alpha = 0.65f)
        },
        label = "drop_ring_color"
    )
    val iconSize = if (circleSize < 50.dp) 21.dp else 23.dp

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .onGloballyPositioned { coords ->
                val rect = coords.boundsInRoot()
                tileBounds = rect
                onBoundsChanged?.invoke(rect)
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onTap)
            .pointerInput(label) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        onDragStart(tileBounds.topLeft + localOffset)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount)
                    },
                    onDragEnd = { onDragFinish() },
                    onDragCancel = { onDragFinish() }
                )
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(circleSize)
                .scale(scale)
                .clip(CircleShape)
                .background(
                    when {
                        isDropHighlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        filledCircle -> color
                        else -> financeColors.circleTileBg
                    }
                )
                .border(
                    width = if (isDropHighlighted) 2.dp else if (isDragging) 0.dp else 1.dp,
                    color = ringColor,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isDragging) {
                DottedSelectionRing(
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (progressRatio != null && progressRatio > 0f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 2.dp.toPx()
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = 360f * progressRatio.coerceIn(0f, 1f),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
            FinanceGlyph(iconKey, label, Modifier.size(circleSize))
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = amountText,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DottedSelectionRing(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val dotRadius = 0.85.dp.toPx()
        val radius = size.minDimension / 2f - dotRadius
        val count = 36
        for (index in 0 until count) {
            val angle = 2.0 * Math.PI * index / count
            drawCircle(
                color = color,
                radius = dotRadius,
                center = Offset(
                    center.x + radius * kotlin.math.cos(angle).toFloat(),
                    center.y + radius * kotlin.math.sin(angle).toFloat()
                )
            )
        }
    }
}

@Composable
private fun ExpenseCircleTile(
    summary: ExpenseCategorySummary,
    monthTotalSpent: Double,
    currencyCode: String,
    assistantLanguage: AssistantLanguage,
    circleSize: Dp,
    isDropHighlighted: Boolean,
    isDragTarget: Boolean = false,
    onTap: () -> Unit,
    onBoundsChanged: (Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val catColor = MaterialTheme.colorScheme.onSurfaceVariant
    val scale by animateFloatAsState(
        targetValue = if (isDropHighlighted) 1.12f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "expense_tile_scale"
    )
    val arcColor = when {
        isDropHighlighted -> MaterialTheme.colorScheme.primary
        summary.budget != null && summary.ratio >= 1f -> financeColors.overspend
        else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f)
    }
    val trackColor = financeColors.cardBorder.copy(alpha = 0.5f)
    val iconSize = if (circleSize < 50.dp) 21.dp else 23.dp

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .onGloballyPositioned { coords ->
                onBoundsChanged(coords.boundsInRoot())
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onTap)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(circleSize)
                .scale(scale)
                .clip(CircleShape)
                .background(
                    if (isDropHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                    else financeColors.circleTileBg
                ),
            contentAlignment = Alignment.Center
        ) {
            val sweepProgress = when {
                isDropHighlighted -> 1f
                summary.budget != null && summary.budget > 0.0 -> summary.ratio.coerceIn(0.04f, 1f)
                summary.spentThisMonth > 0.0 && monthTotalSpent > 0.0 ->
                    (summary.spentThisMonth / monthTotalSpent).toFloat().coerceIn(0.06f, 1f)
                else -> 0f
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackStroke = 1.2.dp.toPx()
                val ringInset = trackStroke / 2f
                drawCircle(
                    color = trackColor,
                    radius = (size.minDimension / 2f) - ringInset,
                    style = Stroke(width = trackStroke)
                )
                if (sweepProgress > 0f) {
                    val progressStroke = if (isDropHighlighted) 2.6.dp.toPx() else 2.dp.toPx()
                    val inset = progressStroke / 2f
                    drawArc(
                        color = arcColor,
                        startAngle = -90f,
                        sweepAngle = 360f * sweepProgress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = androidx.compose.ui.geometry.Size(
                            size.width - progressStroke,
                            size.height - progressStroke
                        ),
                        style = Stroke(width = progressStroke, cap = StrokeCap.Round)
                    )
                }
            }

            FinanceGlyph(summary.category.iconKey, summary.category.name, Modifier.size(circleSize))
            if (isDragTarget && !isDropHighlighted) {
                DottedSelectionRing(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .7f), Modifier.fillMaxSize())
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = FinanceUiText.category(summary.category.name, summary.category.iconKey, assistantLanguage),
            style = MaterialTheme.typography.labelMedium,
            color = if (isDropHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = FinanceUiText.money(summary.spentThisMonth, currencyCode, assistantLanguage),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AddCircleTile(
    onClick: () -> Unit,
    contentDescription: String,
    circleSize: Dp,
    modifier: Modifier = Modifier
) {
    val dashColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val tileTint = LocalFinanceColors.current.circleTileBg.copy(alpha = 0.45f)
    val iconSize = if (circleSize < 50.dp) 20.dp else 22.dp

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(circleSize)
                .clip(CircleShape)
                .background(tileTint),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 1.4.dp.toPx()
                val dashPx = 5.dp.toPx()
                val gapPx = 4.dp.toPx()
                drawCircle(
                    color = dashColor,
                    radius = (size.minDimension - strokeWidth) / 2f,
                    style = Stroke(
                        width = strokeWidth,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, gapPx), 0f)
                    )
                )
            }
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(iconSize)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Add",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MiniSummaryPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    CalmCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
