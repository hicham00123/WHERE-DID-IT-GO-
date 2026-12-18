package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.BudgetProgressBar
import com.example.ui.components.CalmCard
import com.example.ui.theme.LocalFinanceColors
import com.example.util.BudgetPace
import com.example.util.CurrencyFormatter

@Composable
internal fun BudgetPaceCard(
    budget: Double,
    spent: Double,
    start: Long,
    end: Long,
    today: Long,
    currency: String,
    onOpenBudgets: () -> Unit
) {
    val pace = BudgetPace.calculate(budget, spent, start, end, today)
    val colors = LocalFinanceColors.current
    CalmCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("Daily budget guide", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onOpenBudgets) { Text("Edit budget") }
            }
            if (pace == null) {
                Text("Set an overall monthly budget to see a daily spending guide.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(CurrencyFormatter.format(pace.dailyAllowance, currency),
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Average available per day · ${pace.daysLeft} days including today",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                BudgetProgressBar(ratio = (spent / budget).toFloat().coerceIn(0f, 1f))
                Text(
                    if (pace.overBudget) "Over budget by ${CurrencyFormatter.format(-pace.remaining, currency)}"
                    else "${CurrencyFormatter.format(pace.remaining, currency)} remaining",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (pace.overBudget) colors.overspend else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    if (pace.abovePace) "Spending is above the evenly spaced budget pace."
                    else "Spending is within the evenly spaced budget pace.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (pace.abovePace) colors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Based on recorded expenses in this budget cycle.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
