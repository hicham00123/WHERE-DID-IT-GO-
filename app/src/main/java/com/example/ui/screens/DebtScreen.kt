package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DebtDirection
import com.example.data.local.DebtEntity
import com.example.data.local.DebtPaymentEntity
import com.example.ui.DebtSummary
import com.example.ui.ExpenseUiState
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils

private fun personKey(name: String) = name.trim().lowercase()
private fun DebtEntity.isReceivable() = direction == DebtDirection.LENT

@Composable
fun DebtScreen(
    state: ExpenseUiState,
    focusedDebtId: Long?,
    onBack: () -> Unit,
    onAdd: (String, String, Double, Long, Long, String, Boolean, Long?, (Boolean) -> Unit) -> Unit,
    onPay: (Long, Double, Long, Long, Long?, (Boolean) -> Unit) -> Unit,
    onDelete: (DebtEntity) -> Unit,
    onDeletePayment: (DebtPaymentEntity) -> Unit
) {
    var selectedPerson by rememberSaveable { mutableStateOf<String?>(null) }
    var expanded by rememberSaveable { mutableStateOf<Long?>(null) }
    var filter by rememberSaveable { mutableStateOf("All") }
    var categoryFilter by rememberSaveable { mutableLongStateOf(0L) }
    var adding by remember { mutableStateOf(false) }
    var paying by remember { mutableStateOf<DebtSummary?>(null) }
    var deleteDebt by remember { mutableStateOf<DebtEntity?>(null) }
    var deletePayment by remember { mutableStateOf<DebtPaymentEntity?>(null) }
    val currency = state.preferences.currencyCode
    val groups = state.debts.groupBy { personKey(it.debt.person) }
    LaunchedEffect(focusedDebtId) {
        if (focusedDebtId != null) state.debts.firstOrNull { it.debt.id == focusedDebtId }?.let {
            selectedPerson = personKey(it.debt.person)
            expanded = it.debt.id
        }
    }
    LaunchedEffect(groups.keys, selectedPerson) {
        if (selectedPerson != null && selectedPerson !in groups) selectedPerson = null
    }
    BackHandler(enabled = selectedPerson == null) { onBack() }
    BackHandler(enabled = selectedPerson != null) { selectedPerson = null; expanded = null }
    val personEntries = groups[selectedPerson]
    LazyColumn(Modifier.fillMaxSize().widthIn(max = 640.dp),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (personEntries == null) {
            item {
                TextButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, "Back")
                    Text("Transactions")
                }
                Text("Debt & owed", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Loans, unpaid purchases and repayments", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DebtTotal("You owe", CurrencyFormatter.format(state.debts.filterNot { it.debt.isReceivable() }.sumOf { it.remaining }, currency), Modifier.weight(1f))
                    DebtTotal("Owed to you", CurrencyFormatter.format(state.debts.filter { it.debt.isReceivable() }.sumOf { it.remaining }, currency), Modifier.weight(1f))
                }
            }
            item {
                Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("Add debt or receivable") }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("All", "You owe", "Owed to you").forEach {
                        FilterChip(selected = filter == it, onClick = { filter = it }, label = { Text(it) })
                    }
                }
            }
            item {
                DebtChoice("Category", listOf(0L to "All categories") +
                    state.expenseCategories.map { it.id to it.name }, categoryFilter) { categoryFilter = it }
            }
            val salary = state.incomeSources.firstOrNull { it.category.name.equals("Salary", ignoreCase = true) }
            if (salary != null) item {
                val start = state.selectedMonthEpochDay
                val end = DateUtils.endOfBillingMonthEpochDay(start, state.preferences.monthStartDay)
                val allocated = state.debts.filterNot { it.debt.isReceivable() }.flatMap { it.payments }
                    .filter { it.incomeCategoryId == salary.category.id && it.dateEpochDay in start..end }.sumOf { it.amount }
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Salary · " + DateUtils.formatMonthYear(start), fontWeight = FontWeight.SemiBold)
                        Text("Received " + CurrencyFormatter.format(salary.amountThisMonth, currency))
                        Text("Tagged for repayments " + CurrencyFormatter.format(allocated, currency))
                        Text("Not tagged for repayments " + CurrencyFormatter.format(salary.amountThisMonth - allocated, currency),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            val visibleGroups = groups.values.mapNotNull { group ->
                val entries = group.filter {
                    (categoryFilter == 0L || it.debt.categoryId == categoryFilter) &&
                        (filter == "All" || (filter == "Owed to you" && it.debt.isReceivable()) ||
                        (filter == "You owe" && !it.debt.isReceivable()))
                }
                entries.takeIf { it.isNotEmpty() }
            }.sortedBy { it.first().debt.person.lowercase() }
            if (visibleGroups.isEmpty()) item {
                Text("No records yet. Add a person, shop or activity to start tracking.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(visibleGroups, key = { personKey(it.first().debt.person) }) { group ->
                val name = group.first().debt.person
                val owe = group.filterNot { it.debt.isReceivable() }.sumOf { it.remaining }
                val owed = group.filter { it.debt.isReceivable() }.sumOf { it.remaining }
                Surface(onClick = { selectedPerson = personKey(name); expanded = null },
                    shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text("${group.size} records · You owe " + CurrencyFormatter.format(owe, currency) +
                                " · Owed " + CurrencyFormatter.format(owed, currency),
                                style = MaterialTheme.typography.bodySmall)
                        }
                        Text("›", style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }
        } else {
            item {
                TextButton(onClick = { selectedPerson = null; expanded = null }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = null)
                    Text(" All records")
                }
                Text(personEntries.first().debt.person, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Debt history", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(personEntries.sortedByDescending { it.debt.dateEpochDay }, key = { it.debt.id }) { summary ->
                val debt = summary.debt
                val isExpanded = expanded == debt.id
                Surface(onClick = { expanded = if (isExpanded) null else debt.id },
                    shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(debt.note.ifBlank { when (debt.direction) {
                            DebtDirection.LENT -> "Money lent"
                            DebtDirection.BORROWED -> "Money borrowed"
                            else -> "Unpaid purchase"
                        } }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text((if (debt.isReceivable()) "Owed to you" else "You owe") + " · " +
                            CurrencyFormatter.format(summary.remaining, currency) +
                            if (summary.remaining < .005) " · Settled" else " remaining")
                        Text("Original " + CurrencyFormatter.format(debt.amount, currency) + " · " +
                            DateUtils.formatTransactionDate(debt.dateEpochDay), style = MaterialTheme.typography.bodySmall)
                        if (isExpanded) {
                            val category = state.expenseCategories.firstOrNull { it.id == debt.categoryId }?.name
                            val account = state.accounts.firstOrNull { it.account.id == debt.accountId }?.account?.name
                            if (category != null) Text("Category · $category", style = MaterialTheme.typography.bodySmall)
                            if (debt.direction != DebtDirection.PAYABLE) Text("Original account · ${account ?: "Account"}", style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider()
                            Text("Repayment history", fontWeight = FontWeight.SemiBold)
                            if (summary.payments.isEmpty()) Text("No repayments yet", style = MaterialTheme.typography.bodySmall)
                            summary.payments.sortedByDescending { it.dateEpochDay }.forEach { payment ->
                                val bank = state.accounts.firstOrNull { it.account.id == payment.accountId }?.account?.name ?: "Account"
                                val source = state.incomeCategories.firstOrNull { it.id == payment.incomeCategoryId }?.name
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(CurrencyFormatter.format(payment.amount, currency) + " · " +
                                        DateUtils.formatTransactionDate(payment.dateEpochDay) + "\n" + bank +
                                        (source?.let { " · $it" } ?: ""), Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = { deletePayment = payment }) { Text("Remove") }
                                }
                            }
                            if (summary.remaining >= .005) Button(onClick = { paying = summary }) { Text("Record repayment") }
                            TextButton(onClick = { deleteDebt = debt }) { Text("Remove record") }
                        } else Text("Tap for history", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
    if (adding || paying != null) {
        val payment = paying
        DebtEntryDialog(state, payment, onDismiss = { adding = false; paying = null },
            onSubmit = { person, direction, amount, account, day, note, movement, category, income, result ->
                val done: (Boolean) -> Unit = { success ->
                    if (success) { adding = false; paying = null }
                    result(success)
                }
                if (payment == null) onAdd(person, direction, amount, account, day, note, movement, category, done)
                else onPay(payment.debt.id, amount, account, day, income, done)
            })
    }
    deleteDebt?.let { debt ->
        AlertDialog(onDismissRequest = { deleteDebt = null }, title = { Text("Remove this record?") },
            text = { Text("Repayments will also be removed and account movements reversed.") },
            confirmButton = { TextButton(onClick = { onDelete(debt); deleteDebt = null }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { deleteDebt = null }) { Text("Cancel") } })
    }
    deletePayment?.let { payment ->
        AlertDialog(onDismissRequest = { deletePayment = null }, title = { Text("Remove repayment?") },
            text = { Text("The repayment will be reversed in the account balance.") },
            confirmButton = { TextButton(onClick = { onDeletePayment(payment); deletePayment = null }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { deletePayment = null }) { Text("Cancel") } })
    }
}

@Composable
private fun DebtTotal(label: String, amount: String, modifier: Modifier) {
    Column(modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp)).padding(12.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(amount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtEntryDialog(
    state: ExpenseUiState, payment: DebtSummary?, onDismiss: () -> Unit,
    onSubmit: (String, String, Double, Long, Long, String, Boolean, Long?, Long?, (Boolean) -> Unit) -> Unit
) {
    var person by remember { mutableStateOf(payment?.debt?.person ?: "") }
    var direction by remember { mutableStateOf(payment?.debt?.direction ?: DebtDirection.PAYABLE) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var account by remember { mutableLongStateOf(payment?.debt?.accountId ?: state.accounts.firstOrNull()?.account?.id ?: 0L) }
    var category by remember { mutableStateOf(state.expenseCategories.firstOrNull { it.name == "Food" }?.id ?: state.expenseCategories.firstOrNull()?.id) }
    var income by remember { mutableStateOf<Long?>(null) }
    var day by remember { mutableLongStateOf(DateUtils.todayEpochDay()) }
    var movement by remember { mutableStateOf(true) }
    var datePicker by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val value = amount.toDoubleOrNull() ?: 0.0
    val valid = value.isFinite() && value > 0 && account != 0L &&
        (payment != null || (person.isNotBlank() && (direction != DebtDirection.PAYABLE || (category != null && note.isNotBlank())))) &&
        (payment == null || (value <= payment.remaining + .000001 && day >= payment.debt.dateEpochDay))
    AlertDialog(onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (payment == null) "Add debt or receivable" else "Record repayment") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 470.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (payment == null) {
                    DebtChoice("Record type", listOf(
                        DebtDirection.PAYABLE to "Unpaid purchase / activity",
                        DebtDirection.BORROWED to "Money I borrowed",
                        DebtDirection.LENT to "Money I lent"
                    ), direction) {
                        direction = it
                        if (it == DebtDirection.PAYABLE && category == null)
                            category = state.expenseCategories.firstOrNull { cat -> cat.name == "Food" }?.id
                                ?: state.expenseCategories.firstOrNull()?.id
                        else if (it != DebtDirection.PAYABLE) category = null
                    }
                    OutlinedTextField(person, { person = it }, label = { Text("Person or shop") }, singleLine = true)
                    val known = state.debts.map { it.debt.person }.distinctBy { personKey(it) }
                    if (known.isNotEmpty()) DebtChoice("Existing person", known.map { it to it }, person) { person = it }
                    OutlinedTextField(note, { note = it }, label = { Text("Item or activity") }, singleLine = true)
                    val categoryChoices = state.expenseCategories.map { it.id to it.name }
                    DebtChoice("Purpose category", if (direction == DebtDirection.PAYABLE) categoryChoices
                        else listOf(0L to "None") + categoryChoices, category ?: 0L) {
                        category = it.takeIf { id -> id != 0L }
                    }
                } else Text(payment.debt.person + " · " + CurrencyFormatter.format(payment.remaining, state.preferences.currencyCode) + " remaining")
                OutlinedTextField(amount, { if (it.matches(Regex("""\d{0,9}(\.\d{0,2})?"""))) amount = it },
                    label = { Text("Amount (" + state.preferences.currencyCode + ")") }, singleLine = true)
                if (payment != null || direction != DebtDirection.PAYABLE) {
                    DebtChoice(if (payment == null) "Account" else "Payment account",
                        state.accounts.map { it.account.id to it.account.name }, account) { account = it }
                }
                if (payment != null && !payment.debt.isReceivable()) {
                    DebtChoice("Funding source (optional)", listOf(0L to "Unspecified") +
                        state.incomeCategories.map { it.id to it.name }, income ?: 0L) { income = it.takeIf { id -> id != 0L } }
                    Text("Choose Salary if this payment uses your salary. The selected account is updated once.",
                        style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { datePicker = true }) { Text("Date · " + DateUtils.formatTransactionDate(day)) }
                if (payment == null) {
                    Text(when (direction) {
                        DebtDirection.PAYABLE -> "Your account stays unchanged until you pay. Spending is recorded on the payment date."
                        DebtDirection.LENT -> "Lending reduces your account. Repayments add money back."
                        else -> "Borrowing adds money to your account. Repayments reduce it."
                    }, style = MaterialTheme.typography.bodySmall)
                    if (direction != DebtDirection.PAYABLE) Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(movement, { movement = it })
                        Text("Update account for the original loan")
                    }
                }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(enabled = valid && !busy, onClick = {
                busy = true
                onSubmit(person, direction, value, account, day, note, movement, category, income) { success ->
                    busy = false
                    if (!success) error = "Could not save. Check the amount, date and account."
                }
            }) { Text("Save") }
        }, dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } })
    if (datePicker) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = java.util.concurrent.TimeUnit.DAYS.toMillis(day))
        DatePickerDialog(onDismissRequest = { datePicker = false }, confirmButton = {
            TextButton(onClick = {
                picker.selectedDateMillis?.let { day = java.util.concurrent.TimeUnit.MILLISECONDS.toDays(it) }
                datePicker = false
            }) { Text("Done") }
        }, dismissButton = { TextButton(onClick = { datePicker = false }) { Text("Cancel") } }) { DatePicker(state = picker) }
    }
}

@Composable
private fun <T> DebtChoice(label: String, choices: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(label + ": " + (choices.firstOrNull { it.first == selected }?.second ?: "Select"))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            choices.forEach { (id, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = { onSelect(id); expanded = false })
            }
        }
    }
}
