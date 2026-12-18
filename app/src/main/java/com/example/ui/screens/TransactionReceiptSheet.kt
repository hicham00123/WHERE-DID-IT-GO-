package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionType
import com.example.ui.TransactionWithCategory
import com.example.ui.components.FinanceGlyph
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionReceiptSheet(
    item: TransactionWithCategory,
    currency: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tx = item.transaction
    val income = tx.type == TransactionType.INCOME
    val transfer = tx.type == TransactionType.TRANSFER
    val kind = when {
        income -> "Income"
        transfer -> "Transfer"
        tx.type == TransactionType.DEBT_IN || tx.type == TransactionType.DEBT_OUT -> "Debt"
        else -> "Expense"
    }
    val fromName = if (income) item.category?.name ?: "Income" else item.account?.name ?: "Account"
    val fromKey = if (income) item.category?.iconKey ?: "salary" else item.account?.iconKey ?: "cash"
    val toName = when {
        transfer -> item.toAccount?.name ?: "Account"
        income -> item.account?.name ?: "Account"
        else -> item.category?.name ?: "Other"
    }
    val toKey = when {
        transfer -> item.toAccount?.iconKey ?: "bank"
        income -> item.account?.iconKey ?: "cash"
        else -> item.category?.iconKey ?: "other"
    }
    var confirmDelete by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close") }
                Text("Transaction details", Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Edit transaction") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                ReceiptLogo(fromKey, fromName)
                Text(" → ", color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleLarge)
                ReceiptLogo(toKey, toName)
            }
            Text(CurrencyFormatter.format(tx.amount, currency), Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .45f))) {
                ReceiptField("Type", kind)
                ReceiptField("From", fromName)
                ReceiptField("To", toName)
                ReceiptField("Date", DateUtils.formatTransactionDate(tx.dateEpochDay))
                tx.timeMinutes?.let { ReceiptField("Time", DateUtils.formatTimeMinutes(it)) }
                if (tx.subcategory.isNotBlank()) ReceiptField("Subcategory", tx.subcategory)
                if (tx.note.isNotBlank()) ReceiptField("Comment", tx.note)
            }
            TextButton(onClick = { confirmDelete = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Delete transaction", color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete transaction?") },
        text = { Text("This entry will be removed from your history.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) {
            Text("Delete", color = MaterialTheme.colorScheme.error)
        } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
    )
}

@Composable
private fun ReceiptLogo(key: String, name: String) {
    Box(Modifier.size(46.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center) {
        FinanceGlyph(key, name, Modifier.fillMaxSize())
    }
}

@Composable
private fun ReceiptField(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium)
        Text(value, Modifier.weight(1.5f), textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .15f))
}
