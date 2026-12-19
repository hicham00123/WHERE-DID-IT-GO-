package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.ThemeMode
import com.example.ui.ExpenseUiState
import com.example.ui.components.CalmCard
import com.example.ui.theme.LocalFinanceColors
import com.example.util.CurrencyFormatter
import com.example.util.AssistantLanguage
import androidx.compose.material3.Switch

@Composable
fun SettingsScreen(
    state: ExpenseUiState,
    onSelectCurrency: (String) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectMonthStart: (Int) -> Unit,
    assistantLanguage: AssistantLanguage,
    onSelectAssistantLanguage: (AssistantLanguage) -> Unit,
    onOpenCompanionStudio: () -> Unit,
    onOpenFinanceNews: () -> Unit,
    puppyRoaming: Boolean,
    onPuppyRoaming: (Boolean) -> Unit,
    puppyVoice: Boolean,
    onPuppyVoice: (Boolean) -> Unit,
    puppyInsights: Boolean,
    onPuppyInsights: (Boolean) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenBudgets: () -> Unit,
    onExportCsv: () -> Unit,
    onClearSampleData: () -> Unit,
    onResetAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val context = LocalContext.current
    var showMonthDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showAssistantLanguageDialog by remember { mutableStateOf(false) }
    val currentCurrency = remember(state.preferences.currencyCode) {
        CurrencyFormatter.optionFor(state.preferences.currencyCode)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Where Did It Go? • Private offline storage",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                SettingsGroup("General") {
                    SettingsLine(Icons.Rounded.CurrencyExchange, "Main currency", currentCurrency.code, { showCurrencyDialog = true }, Modifier.testTag("settings_currency_button"))
                    SettingsLine(Icons.Rounded.DarkMode, "Appearance", state.preferences.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }, { showThemeDialog = true })
                    SettingsLine(Icons.Rounded.CalendarToday, "Month starts on", state.preferences.monthStartDay.toString(), { showMonthDialog = true })
                    SettingsLine(Icons.Rounded.Language, "Puppy voice language", assistantLanguage.label, { showAssistantLanguageDialog = true })
                }
            }
            item {
                SettingsGroup("Puppy companion") {
                    SettingsLine(Icons.Rounded.Star, "Companion studio", "Preview and customize", onOpenCompanionStudio)
                    SettingsLine(Icons.Rounded.Savings, "Finance news", "Text headlines", onOpenFinanceNews)
                    PuppyToggle("Move around", puppyRoaming, onPuppyRoaming)
                    PuppyToggle("Spoken messages", puppyVoice, onPuppyVoice)
                    PuppyToggle("Monthly insights", puppyInsights, onPuppyInsights)
                }
            }
            item {
                SettingsGroup("Manage") {
                    SettingsLine(Icons.Rounded.AccountBalanceWallet, "Accounts", "${state.accounts.size}", onOpenAccounts, Modifier.testTag("settings_accounts_button"))
                    SettingsLine(Icons.Rounded.Category, "Categories", "${state.categories.size}", onOpenCategories, Modifier.testTag("settings_categories_button"))
                    SettingsLine(Icons.Rounded.Savings, "Monthly budgets", "", onOpenBudgets, Modifier.testTag("settings_budgets_button"))
                }
            }
            item {
                SettingsGroup("Data") {
                    SettingsLine(Icons.Rounded.Download, "Export CSV", "", onExportCsv, Modifier.testTag("settings_export_csv_button"))
                    if (state.hasSampleTransactions) {
                        SettingsLine(Icons.Rounded.AutoDelete, "Clear sample data", "", onClearSampleData, Modifier.testTag("settings_clear_sample_button"))
                    }
                    SettingsLine(Icons.Rounded.RestartAlt, "Reset all data", "", { showResetConfirmDialog = true }, Modifier.testTag("settings_reset_all_button"))
                }
            }
            item {
                SettingsGroup("About") {
                    SettingsLine(Icons.Rounded.Email, "Send feedback", "", {
                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND)
                            .setType("text/plain").putExtra(android.content.Intent.EXTRA_SUBJECT, "Where Did It Go? feedback")
                        runCatching { context.startActivity(android.content.Intent.createChooser(intent, "Send feedback")) }
                    })
                    SettingsLine(Icons.Rounded.Star, "Rate the app", "", {
                        val uri = android.net.Uri.parse("market://details?id=${context.packageName}")
                        runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri)) }
                            .onFailure { android.widget.Toast.makeText(context, "No app store available", android.widget.Toast.LENGTH_SHORT).show() }
                    })
                }
            }
            item {
                Text("Where Did It Go? • Private offline storage", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp))
            }
        }
    }

    if (showAssistantLanguageDialog) {
        AlertDialog(onDismissRequest = { showAssistantLanguageDialog = false },
            title = { Text("Puppy voice language") },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(AssistantLanguage.entries.size) { index ->
                        val language = AssistantLanguage.entries[index]
                        Row(Modifier.fillMaxWidth().clickable {
                            onSelectAssistantLanguage(language); showAssistantLanguageDialog = false
                        }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = assistantLanguage == language, onClick = null)
                            Spacer(Modifier.width(12.dp)); Text(language.label)
                        }
                    }
                }
            }, confirmButton = { TextButton(onClick = { showAssistantLanguageDialog = false }) { Text("Close") } })
    }
    if (showMonthDialog) {
        AlertDialog(
            onDismissRequest = { showMonthDialog = false },
            title = { Text("Month starts on") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(28) { index ->
                        val day = index + 1
                        Row(Modifier.fillMaxWidth().clickable { onSelectMonthStart(day); showMonthDialog = false }
                            .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = state.preferences.monthStartDay == day, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(day.toString())
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMonthDialog = false }) { Text("Close") } }
        )
    }
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Appearance") },
            text = {
                Column {
                    listOf(ThemeMode.DARK to "Dark", ThemeMode.LIGHT to "Light", ThemeMode.SYSTEM to "System").forEach { (mode, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onSelectThemeMode(mode); showThemeDialog = false }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = state.preferences.themeMode == mode, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showThemeDialog = false }) { Text("Close") } }
        )
    }
    if (showCurrencyDialog) {
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            title = { Text("Choose Currency") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CurrencyFormatter.supportedCurrencies.forEach { option ->
                        Surface(
                            onClick = {
                                onSelectCurrency(option.code)
                                showCurrencyDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = state.preferences.currencyCode == option.code,
                                    onClick = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${option.code} (${option.symbol})",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.width(110.dp)
                                )
                                Text(
                                    text = option.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCurrencyDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Reset all data?") },
            text = {
                Text(
                    "This permanently deletes all your logged expenses, income, custom categories, and budget limits on this device. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetAllData()
                        showResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = financeColors.overspend)
                ) {
                    Text("Reset Everything", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    titleColor: Color = MaterialTheme.colorScheme.onSurface
) {
    CalmCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
        CalmCard(modifier = Modifier.fillMaxWidth()) { Column { content() } }
    }
}

@Composable
private fun PuppyToggle(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SettingsLine(icon: ImageVector, title: String, value: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (value.isNotEmpty()) {
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
