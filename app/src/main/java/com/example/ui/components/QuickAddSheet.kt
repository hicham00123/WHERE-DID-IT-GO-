package com.example.ui.components

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.AccountWithBalance
import com.example.ui.theme.LocalFinanceColors
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    editingTransaction: TransactionEntity?,
    initialType: String = TransactionType.EXPENSE,
    initialCategoryId: Long? = null,
    initialAccountId: Long? = null,
    initialToAccountId: Long? = null,
    accounts: List<AccountWithBalance>,
    expenseCategories: List<CategoryEntity>,
    incomeCategories: List<CategoryEntity>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (
        existing: TransactionEntity?,
        amount: Double,
        type: String,
        categoryId: Long,
        accountId: Long?,
        toAccountId: Long?,
        note: String,
        dateEpochDay: Long,
        subcategory: String
    ) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)? = null,
    onOpenCategoryManager: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val financeColors = LocalFinanceColors.current
    val haptic = LocalHapticFeedback.current

    val resolvedInitialType = editingTransaction?.type ?: initialType
    var type by remember(editingTransaction, initialType) { mutableStateOf(resolvedInitialType) }

    val initialAmountStr = remember(editingTransaction) {
        editingTransaction?.amount?.let { amt ->
            if (amt % 1.0 == 0.0) amt.toLong().toString() else amt.toString()
        } ?: ""
    }
    var amountInput by remember(editingTransaction) { mutableStateOf(initialAmountStr) }
    var note by remember(editingTransaction) { mutableStateOf(editingTransaction?.note ?: "") }
    var dateEpochDay by remember(editingTransaction) {
        mutableLongStateOf(editingTransaction?.dateEpochDay ?: DateUtils.todayEpochDay())
    }

    val activeCategories = when (type) {
        TransactionType.INCOME -> incomeCategories
        else -> expenseCategories
    }

    var selectedCategoryId by remember(editingTransaction, type, initialCategoryId) {
        val candidate = editingTransaction?.categoryId ?: initialCategoryId
        val valid = candidate != null && activeCategories.any { it.id == candidate }
        mutableLongStateOf(
            if (valid && candidate != null) candidate else (activeCategories.firstOrNull()?.id ?: 0L)
        )
    }

    LaunchedEffect(activeCategories, type) {
        if (activeCategories.isNotEmpty() && activeCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = activeCategories.first().id
        }
    }

    var selectedAccountId by remember(editingTransaction, initialAccountId, accounts) {
        val candidate = editingTransaction?.accountId ?: initialAccountId
        val valid = candidate != null && accounts.any { it.account.id == candidate }
        mutableLongStateOf(
            if (valid && candidate != null) candidate else (accounts.firstOrNull()?.account?.id ?: 0L)
        )
    }

    var selectedToAccountId by remember(editingTransaction, initialToAccountId, accounts) {
        val candidate = editingTransaction?.toAccountId ?: initialToAccountId
        val fallback = accounts.firstOrNull { it.account.id != selectedAccountId }?.account?.id
            ?: accounts.firstOrNull()?.account?.id ?: 0L
        mutableLongStateOf(candidate ?: fallback)
    }

    var subcategory by remember(editingTransaction) { mutableStateOf(editingTransaction?.subcategory ?: "") }
    var showSubcategory by remember { mutableStateOf(false) }
    var typeMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
    val selectedAccount = accounts.firstOrNull { it.account.id == selectedAccountId }?.account
    val selectedToAccount = accounts.firstOrNull { it.account.id == selectedToAccountId }?.account
    val selectedCategory = activeCategories.firstOrNull { it.id == selectedCategoryId }
    val valid = parsedAmount.isFinite() && parsedAmount > 0 && selectedAccount != null &&
        selectedCategory != null && (type != TransactionType.TRANSFER ||
        (selectedToAccount != null && selectedToAccountId != selectedAccountId))
    var chooser by remember { mutableStateOf<String?>(null) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var openManagerAfterDiscard by remember { mutableStateOf(false) }
    LaunchedEffect(confirmDiscard) {
        if (confirmDiscard) sheetState.show()
    }
    val initialSnapshot = remember {
        listOf(initialAmountStr, editingTransaction?.note ?: "", (editingTransaction?.dateEpochDay
            ?: DateUtils.todayEpochDay()).toString(), resolvedInitialType,
            selectedCategoryId.toString(), selectedAccountId.toString(), selectedToAccountId.toString(), subcategory)
    }
    val dirty = listOf(amountInput, note, dateEpochDay.toString(), type, selectedCategoryId.toString(),
        selectedAccountId.toString(), selectedToAccountId.toString(), subcategory) != initialSnapshot
    val close = { if (dirty) confirmDiscard = true else onDismiss() }
    val kind = when (type) {
        TransactionType.INCOME -> "Income"
        TransactionType.TRANSFER -> "Transfer"
        else -> "Expense"
    }
    fun keyPress(key: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (key) {
            "DEL" -> amountInput = amountInput.dropLast(if (amountInput.isEmpty()) 0 else 1)
            "." -> if (!amountInput.contains(".")) amountInput = if (amountInput.isEmpty()) "0." else "$amountInput."
            else -> {
                val dot = amountInput.indexOf('.')
                if (amountInput.length < 12 && (dot < 0 || amountInput.length - dot <= 2)) {
                    amountInput = if (amountInput == "0") key else "$amountInput$key"
                }
            }
        }
    }
    fun save() {
        if (!valid) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onSave(editingTransaction, parsedAmount, type, selectedCategoryId, selectedAccountId,
            if (type == TransactionType.TRANSFER) selectedToAccountId else null, note, dateEpochDay, subcategory)
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = { if (dirty) confirmDiscard = true else onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = null
    ) {
        Column(
            Modifier.fillMaxWidth().fillMaxHeight(.94f).navigationBarsPadding()
                .padding(horizontal = 18.dp).padding(top = 8.dp, bottom = 12.dp)
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Spacer(Modifier.width(34.dp).height(4.dp)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .22f), CircleShape))
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).clickable { close() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text((if (editingTransaction == null) "Create " else "Edit ") + kind,
                        Modifier.clip(RoundedCornerShape(12.dp)).clickable { typeMenu = true }.padding(8.dp),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    DropdownMenu(expanded = typeMenu, onDismissRequest = { typeMenu = false }) {
                        listOf(TransactionType.EXPENSE to "Expense", TransactionType.INCOME to "Income",
                            TransactionType.TRANSFER to "Transfer").forEach { (value, label) ->
                            DropdownMenuItem(text = { Text(label) }, enabled = value != TransactionType.TRANSFER || accounts.size >= 2,
                                onClick = { type = value; subcategory = ""; typeMenu = false })
                        }
                    }
                }
                Box(Modifier.size(46.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = if (valid) 1f else .78f))
                    .clickable(enabled = valid) { save() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, "Save transaction", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                Row(Modifier.padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(46.dp).clip(CircleShape).clickable {
                        chooser = if (type == TransactionType.INCOME) "Category" else "Account"
                    }) {
                        if (type == TransactionType.INCOME) {
                            FinanceGlyph(selectedCategory?.iconKey ?: "", selectedCategory?.name ?: "Income", Modifier.fillMaxSize())
                        } else {
                            FinanceGlyph(selectedAccount?.iconKey ?: "", selectedAccount?.name ?: "Account", Modifier.fillMaxSize())
                        }
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(Modifier.size(46.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant).clickable {
                            chooser = when (type) {
                                TransactionType.TRANSFER -> "To account"
                                TransactionType.INCOME -> "Account"
                                else -> "Category"
                            }
                        }, contentAlignment = Alignment.Center) {
                        if (type == TransactionType.TRANSFER) {
                            FinanceGlyph(selectedToAccount?.iconKey ?: "", selectedToAccount?.name ?: "Account", Modifier.fillMaxSize())
                        } else if (type == TransactionType.INCOME) {
                            FinanceGlyph(selectedAccount?.iconKey ?: "", selectedAccount?.name ?: "Account", Modifier.fillMaxSize())
                        } else {
                            FinanceGlyph(selectedCategory?.iconKey ?: "", selectedCategory?.name ?: "Category", Modifier.fillMaxSize())
                        }
                    }
                }
                Text("Amount", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.padding(top = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
                    Text(amountInput.ifEmpty { "0" }, style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Text(" " + currencyCode, Modifier.padding(bottom = 4.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .65f))
                TransactionField("Date", DateUtils.formatTransactionDate(dateEpochDay), true) { showDatePicker = true }
                TransactionField("Subcategory", subcategory.ifBlank { "None" }, true) { showSubcategory = true }
                BasicTextField(note, { note = it }, Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { inner ->
                        Box {
                            if (note.isEmpty()) Text("Comment", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .45f))
                            inner()
                        }
                    })
                if (editingTransaction != null && onDelete != null) {
                    TextButton(onClick = { confirmDelete = true }) { Text("Delete transaction", color = financeColors.overspend) }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"),
                    listOf(".", "0", "DEL")).forEach { keys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        keys.forEach { key ->
                            val transparent = key == "." || key == "DEL"
                            Surface(onClick = { keyPress(key) }, modifier = Modifier.weight(1f).height(46.dp)
                                .testTag("keypad_" + key), shape = RoundedCornerShape(9.dp),
                                color = if (transparent) Color.Transparent else Color(0xFF49474F)) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "DEL") Icon(Icons.AutoMirrored.Rounded.Backspace, "Backspace")
                                    else Text(key, style = MaterialTheme.typography.titleLarge, color = Color(0xFFF0F0F2))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showSubcategory) {
        var input by remember { mutableStateOf(subcategory) }
        AlertDialog(onDismissRequest = { showSubcategory = false }, title = { Text("Subcategory") },
            text = { OutlinedTextField(input, { input = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = { TextButton(onClick = { subcategory = input.trim(); showSubcategory = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { subcategory = ""; showSubcategory = false }) { Text("Clear") } })
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis =
            java.util.concurrent.TimeUnit.DAYS.toMillis(dateEpochDay))
        DatePickerDialog(onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { dateEpochDay = java.util.concurrent.TimeUnit.MILLISECONDS.toDays(it) }
                    showDatePicker = false
                }) { Text("Done") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = dateState) }
    }

    chooser?.let { field ->
        AlertDialog(onDismissRequest = { chooser = null },
            title = { Text(if (field == "Category" && type == TransactionType.INCOME) "Select income source" else "Select $field") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    if (field == "Category") {
                        activeCategories.forEach { category ->
                            ChoiceRow(category.name, category.id == selectedCategoryId) {
                                selectedCategoryId = category.id
                                chooser = null
                            }
                        }
                        TextButton(onClick = {
                            chooser = null
                            if (dirty) {
                                openManagerAfterDiscard = true
                                confirmDiscard = true
                            } else { onDismiss(); onOpenCategoryManager() }
                        }) {
                            Text("Manage categories")
                        }
                    } else {
                        accounts.filter { field != "To account" || it.account.id != selectedAccountId }.forEach { item ->
                            val account = item.account
                            ChoiceRow(account.name, account.id == if (field == "Account") selectedAccountId else selectedToAccountId) {
                                if (field == "Account") {
                                    selectedAccountId = account.id
                                    if (selectedToAccountId == account.id) {
                                        selectedToAccountId = accounts.firstOrNull { it.account.id != account.id }?.account?.id ?: 0L
                                    }
                                } else selectedToAccountId = account.id
                                chooser = null
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { chooser = null }) { Text("Done") } })
    }
    if (confirmDiscard) {
        AlertDialog(onDismissRequest = { confirmDiscard = false }, title = { Text("Discard changes?") },
            text = { Text("Your unsaved transaction changes will be lost.") },
            confirmButton = { TextButton(onClick = {
                confirmDiscard = false
                onDismiss()
                if (openManagerAfterDiscard) onOpenCategoryManager()
                openManagerAfterDiscard = false
            }) { Text("Discard") } },
            dismissButton = { TextButton(onClick = {
                confirmDiscard = false
                openManagerAfterDiscard = false
            }) { Text("Keep editing") } })
    }
    if (confirmDelete && editingTransaction != null && onDelete != null) {
        AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Delete transaction?") },
            text = { Text("This entry will be removed from your transactions.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete(editingTransaction); onDismiss() }) {
                Text("Delete", color = financeColors.overspend)
            } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } })
    }
}

@Composable
private fun TransactionField(label: String, value: String, editable: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().then(if (editable) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.weight(1.4f), textAlign = TextAlign.End, maxLines = 2,
            overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        if (editable) Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = .16f))
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (selected) Icon(Icons.Rounded.Check, "Selected", tint = MaterialTheme.colorScheme.primary)
    }
}

