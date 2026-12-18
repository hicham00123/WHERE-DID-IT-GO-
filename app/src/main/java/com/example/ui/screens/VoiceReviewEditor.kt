package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionType
import com.example.ui.ExpenseUiState
import com.example.ui.components.FinanceGlyph
import com.example.util.DateUtils
import com.example.util.ParsedVoiceTransaction
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceReviewEditor(
    value: ParsedVoiceTransaction,
    state: ExpenseUiState,
    onChange: (ParsedVoiceTransaction) -> Unit,
    onValidityChange: (Boolean) -> Unit
) {
    var amountText by remember { mutableStateOf(value.amount.toString().removeSuffix(".0")) }
    var timeText by remember { mutableStateOf(value.timeMinutes?.let(DateUtils::formatTimeMinutes) ?: "") }
    var showDate by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) }
    val parts = timeText.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull()
    val m = parts.getOrNull(1)?.toIntOrNull()
    val validTime = timeText.isBlank() || (parts.size == 2 && h != null && m != null && h in 0..23 && m in 0..59)
    LaunchedEffect(validTime) { onValidityChange(validTime) }
    val accounts = state.accounts.map { it.account.id to it.account.name }
    val categories = (if (value.type == TransactionType.INCOME) state.incomeCategories else state.expenseCategories)
        .map { it.id to it.name }
    val account = state.accounts.firstOrNull { it.account.id == value.accountId }?.account
    val category = (state.incomeCategories + state.expenseCategories).firstOrNull { it.id == value.categoryId }
    val toAccount = state.accounts.firstOrNull { it.account.id == value.toAccountId }?.account
    val income = value.type == TransactionType.INCOME
    val transfer = value.type == TransactionType.TRANSFER
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        ReviewLogo(if (income) category?.iconKey else account?.iconKey, if (income) category?.name else account?.name)
        Text(" → ", color = MaterialTheme.colorScheme.onSurfaceVariant)
        ReviewLogo(if (transfer) toAccount?.iconKey else if (income) account?.iconKey else category?.iconKey,
            if (transfer) toAccount?.name else if (income) account?.name else category?.name)
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .5f))) {
        if (income) {
            ReviewChoice("From", categories, value.categoryId) { onChange(value.copy(categoryId = it)) }
            ReviewChoice("To", accounts, value.accountId) { onChange(value.copy(accountId = it)) }
        } else {
            ReviewChoice("From", accounts, value.accountId) { onChange(value.copy(accountId = it)) }
            if (transfer) ReviewChoice("To", accounts.filter { it.first != value.accountId }, value.toAccountId) {
                onChange(value.copy(toAccountId = it))
            } else ReviewChoice("To", categories, value.categoryId) { onChange(value.copy(categoryId = it)) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("Amount", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(amountText, {
                amountText = it
                onChange(value.copy(amount = it.replace(',', '.').toDoubleOrNull()?.takeIf { n -> n.isFinite() } ?: 0.0))
            }, Modifier.width(130.dp), singleLine = true, isError = value.amount <= 0)
        }
    }
    TextButton(onClick = { more = !more }) { Text(if (more) "Hide details" else "Edit name, date and time") }
    if (more) {
        OutlinedTextField(value.note, { onChange(value.copy(note = it)) }, Modifier.fillMaxWidth(),
            label = { Text("Name or description") }, singleLine = true)
        OutlinedButton(onClick = { showDate = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Date: " + DateUtils.formatTransactionDate(value.dateEpochDay))
        }
        OutlinedTextField(timeText, {
            timeText = it
            val p = it.split(":")
            val hour = p.getOrNull(0)?.toIntOrNull()
            val minute = p.getOrNull(1)?.toIntOrNull()
            val minutes = if (p.size == 2 && hour != null && minute != null && hour in 0..23 && minute in 0..59) hour * 60 + minute else null
            onChange(value.copy(timeMinutes = minutes))
        }, Modifier.fillMaxWidth(), label = { Text("Time (HH:mm, optional)") }, singleLine = true, isError = !validTime)
    }
    if (showDate) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = TimeUnit.DAYS.toMillis(value.dateEpochDay))
        DatePickerDialog(onDismissRequest = { showDate = false }, confirmButton = {
            TextButton(onClick = {
                picker.selectedDateMillis?.let { onChange(value.copy(dateEpochDay = TimeUnit.MILLISECONDS.toDays(it))) }
                showDate = false
            }) { Text("Done") }
        }, dismissButton = { TextButton(onClick = { showDate = false }) { Text("Cancel") } }) {
            DatePicker(state = picker)
        }
    }
}

@Composable
private fun ReviewLogo(key: String?, name: String?) {
    Box(Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center) {
        FinanceGlyph(key ?: "other", name ?: "Other", Modifier.fillMaxSize())
    }
}

@Composable
private fun ReviewChoice(label: String, choices: List<Pair<Long, String>>, selected: Long?, onSelect: (Long) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(Modifier.fillMaxWidth().clickable { expanded = true }.padding(horizontal = 16.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(choices.firstOrNull { it.first == selected }?.second ?: "Select", fontWeight = FontWeight.SemiBold)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            choices.forEach { (id, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = { onSelect(id); expanded = false })
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .18f))
}
