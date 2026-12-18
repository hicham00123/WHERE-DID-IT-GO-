package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.ExpenseUiState
import com.example.ui.HistoryDateFilter
import com.example.ui.HistoryTypeFilter
import com.example.ui.components.CalmCard
import com.example.ui.components.SwipeableTransactionRow
import com.example.ui.theme.CategoryIcons
import com.example.ui.theme.LocalFinanceColors
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    state: ExpenseUiState,
    onBack: (() -> Unit)? = null,
    onSearchChange: (String) -> Unit,
    onTypeFilterChange: (HistoryTypeFilter) -> Unit,
    onCategoryFilterChange: (Long?) -> Unit,
    onDateFilterChange: (HistoryDateFilter, Long?, Long?) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (onBack != null) {
        BackHandler { onBack() }
    }

    val filter = state.historyFilter
    val currency = state.preferences.currencyCode
    var showDateRangeDialog by remember { mutableStateOf(false) }

    val totalFilteredExpenses = remember(state.filteredHistory) {
        state.filteredHistory
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .sumOf { it.transaction.amount }
    }
    val totalFilteredIncome = remember(state.filteredHistory) {
        state.filteredHistory
            .filter { it.transaction.type == TransactionType.INCOME }
            .sumOf { it.transaction.amount }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    Text(
                        text = "Transactions",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = filter.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search note, category, account, or amount") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = "Search")
                    },
                    trailingIcon = {
                        if (filter.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HistoryTypeFilter.entries) { typeOpt ->
                        FilterChip(
                            selected = filter.typeFilter == typeOpt,
                            onClick = { onTypeFilterChange(typeOpt) },
                            label = { Text(typeOpt.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }

                    items(HistoryDateFilter.entries) { dateOpt ->
                        val isCustom = dateOpt == HistoryDateFilter.CUSTOM
                        val labelText = if (isCustom && filter.dateFilter == HistoryDateFilter.CUSTOM &&
                            filter.customStartEpochDay != null && filter.customEndEpochDay != null
                        ) {
                            "${DateUtils.formatTransactionDate(filter.customStartEpochDay)} – ${DateUtils.formatTransactionDate(filter.customEndEpochDay)}"
                        } else {
                            dateOpt.label
                        }

                        FilterChip(
                            selected = filter.dateFilter == dateOpt,
                            onClick = {
                                if (isCustom) {
                                    showDateRangeDialog = true
                                } else {
                                    onDateFilterChange(dateOpt, null, null)
                                }
                            },
                            leadingIcon = if (isCustom) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.DateRange,
                                        contentDescription = "Custom range",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = { Text(labelText) }
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = filter.selectedCategoryId == null,
                            onClick = { onCategoryFilterChange(null) },
                            label = { Text("All categories") }
                        )
                    }
                    items(state.categories, key = { it.id }) { cat ->
                        val catColor = CategoryIcons.colorFor(cat.colorHex)
                        FilterChip(
                            selected = filter.selectedCategoryId == cat.id,
                            onClick = {
                                onCategoryFilterChange(
                                    if (filter.selectedCategoryId == cat.id) null else cat.id
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = CategoryIcons.iconFor(cat.iconKey),
                                    contentDescription = null,
                                    tint = catColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }

            item {
                CalmCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${state.filteredHistory.size} entries",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (totalFilteredIncome > 0) {
                                Text(
                                    text = "+${CurrencyFormatter.format(totalFilteredIncome, currency)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = LocalFinanceColors.current.income
                                )
                            }
                            Text(
                                text = "-${CurrencyFormatter.format(totalFilteredExpenses, currency)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (state.filteredHistory.isEmpty()) {
                item {
                    CalmCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "No matching transactions",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Try adjusting your search or clearing active filters.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = state.filteredHistory,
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
        }
    }

    if (showDateRangeDialog) {
        val rangeState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDateRangeDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val start = rangeState.selectedStartDateMillis?.let { DateUtils.millisToEpochDay(it) }
                        val end = rangeState.selectedEndDateMillis?.let { DateUtils.millisToEpochDay(it) } ?: start
                        if (start != null && end != null) {
                            onDateFilterChange(HistoryDateFilter.CUSTOM, start, end)
                        }
                        showDateRangeDialog = false
                    },
                    enabled = rangeState.selectedStartDateMillis != null
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangeDialog = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DateRangePicker(
                state = rangeState,
                modifier = Modifier.height(420.dp)
            )
        }
    }
}
