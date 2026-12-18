package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsSheet(
    state: ExpenseUiState,
    onDismiss: () -> Unit,
    onAdd: (String, String, Double, Long, Long, String, Boolean, (Boolean) -> Unit) -> Unit,
    onPay: (Long, Double, Long, Long, (Boolean) -> Unit) -> Unit,
    onDelete: (DebtEntity) -> Unit,
    onDeletePayment: (DebtPaymentEntity) -> Unit
) {
    var form by remember { mutableStateOf<DebtSummary?>(null) }
    var adding by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf<Long?>(null) }
    var deleteDebt by remember { mutableStateOf<DebtEntity?>(null) }
    var deletePayment by remember { mutableStateOf<DebtPaymentEntity?>(null) }
    val currency = state.preferences.currencyCode
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Money owed", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            val lent = state.debts.filter { it.debt.direction == DebtDirection.LENT }.sumOf { it.remaining }
            val borrowed = state.debts.filter { it.debt.direction == DebtDirection.BORROWED }.sumOf { it.remaining }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DebtTotal("Owed to you", CurrencyFormatter.format(lent, currency), Modifier.weight(1f))
                DebtTotal("You owe", CurrencyFormatter.format(borrowed, currency), Modifier.weight(1f))
            }
            Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("Add a debt") }
            if (state.debts.isEmpty()) Text("Track money you lend or borrow and record repayments.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            state.debts.forEach { summary ->
                val debt = summary.debt
                val isExpanded = expanded == debt.id
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .55f),
                    onClick = { expanded = if (isExpanded) null else debt.id }) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(debt.person, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(if (debt.direction == DebtDirection.LENT) "Owes you" else "You owe",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(CurrencyFormatter.format(summary.remaining, currency) +
                            if (summary.remaining < .005) " · Settled" else " remaining",
                            fontWeight = FontWeight.Bold)
                        if (isExpanded) {
                            Text("Started " + DateUtils.formatTransactionDate(debt.dateEpochDay) +
                                " · " + (state.accounts.firstOrNull { it.account.id == debt.accountId }?.account?.name ?: "Account"),
                                style = MaterialTheme.typography.bodySmall)
                            if (debt.note.isNotBlank()) Text(debt.note)
                            summary.payments.forEach { payment ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(CurrencyFormatter.format(payment.amount, currency) + " · " +
                                        DateUtils.formatTransactionDate(payment.dateEpochDay), Modifier.weight(1f))
                                    TextButton(onClick = { deletePayment = payment }) { Text("Remove") }
                                }
                            }
                            Row {
                                if (summary.remaining >= .005) TextButton(onClick = { form = summary }) { Text("Record repayment") }
                                TextButton(onClick = { deleteDebt = debt }) { Text("Remove debt") }
                            }
                        } else Text("Tap for details", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
        }
    }
    if (adding || form != null) {
        val payment = form
        DebtForm(state, payment, onDismiss = { adding = false; form = null },
            onSubmit = { person, direction, amount, account, day, note, movement, result ->
                val done: (Boolean) -> Unit = { success ->
                    if (success) { adding = false; form = null }
                    result(success)
                }
                if (payment == null) onAdd(person, direction, amount, account, day, note, movement, done)
                else onPay(payment.debt.id, amount, account, day, done)
            })
    }
    deleteDebt?.let { debt ->
        AlertDialog(onDismissRequest = { deleteDebt = null }, title = { Text("Remove this debt?") },
            text = { Text("Its repayments will also be removed and its account movements reversed.") },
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
private fun DebtForm(
    state: ExpenseUiState,
    payment: DebtSummary?,
    onDismiss: () -> Unit,
    onSubmit: (String, String, Double, Long, Long, String, Boolean, (Boolean) -> Unit) -> Unit
) {
    var person by remember { mutableStateOf(payment?.debt?.person ?: "") }
    var direction by remember { mutableStateOf(payment?.debt?.direction ?: DebtDirection.LENT) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var account by remember { mutableStateOf(state.accounts.firstOrNull()?.account?.id ?: 0L) }
    var day by remember { mutableLongStateOf(DateUtils.todayEpochDay()) }
    var movement by remember { mutableStateOf(true) }
    var accountMenu by remember { mutableStateOf(false) }
    var datePicker by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val value = amount.toDoubleOrNull() ?: 0.0
    val valid = value.isFinite() && value > 0 && account != 0L &&
        (payment != null || person.isNotBlank()) &&
        (payment == null || (value <= payment.remaining + .000001 && day >= payment.debt.dateEpochDay))
    AlertDialog(onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (payment == null) "Add a debt" else "Record repayment") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (payment == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(direction == DebtDirection.LENT, { direction = DebtDirection.LENT }, label = { Text("Owes me") })
                        FilterChip(direction == DebtDirection.BORROWED, { direction = DebtDirection.BORROWED }, label = { Text("I owe") })
                    }
                    OutlinedTextField(person, { person = it }, label = { Text("Person") }, singleLine = true)
                } else Text(payment.debt.person + " · " + CurrencyFormatter.format(payment.remaining, state.preferences.currencyCode) + " remaining")
                OutlinedTextField(amount, { if (it.matches(Regex("""\d{0,9}(\.\d{0,2})?"""))) amount = it },
                    label = { Text("Amount (" + state.preferences.currencyCode + ")") }, singleLine = true)
                Box {
                    OutlinedButton(onClick = { accountMenu = true }) {
                        Text(state.accounts.firstOrNull { it.account.id == account }?.account?.name ?: "Select account")
                    }
                    DropdownMenu(expanded = accountMenu, onDismissRequest = { accountMenu = false }) {
                        state.accounts.forEach { item ->
                            DropdownMenuItem(text = { Text(item.account.name) }, onClick = { account = item.account.id; accountMenu = false })
                        }
                    }
                }
                TextButton(onClick = { datePicker = true }) { Text("Date · " + DateUtils.formatTransactionDate(day)) }
                if (payment == null) {
                    OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(movement, { movement = it })
                        Text("Update account balance for this loan")
                    }
                    Text("Turn off for a debt that already existed.", style = MaterialTheme.typography.bodySmall)
                }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(enabled = valid && !busy, onClick = {
                busy = true
                onSubmit(person, direction, value, account, day, note, movement) { success ->
                    busy = false
                    if (!success) error = "Could not save. Check the amount, date and account."
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } })
    if (datePicker) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = java.util.concurrent.TimeUnit.DAYS.toMillis(day))
        DatePickerDialog(onDismissRequest = { datePicker = false },
            confirmButton = { TextButton(onClick = {
                picker.selectedDateMillis?.let { day = java.util.concurrent.TimeUnit.MILLISECONDS.toDays(it) }
                datePicker = false
            }) { Text("Done") } },
            dismissButton = { TextButton(onClick = { datePicker = false }) { Text("Cancel") } }) { DatePicker(picker) }
    }
}
