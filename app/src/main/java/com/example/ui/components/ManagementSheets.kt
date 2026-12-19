package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionType
import com.example.ui.AccountWithBalance
import com.example.ui.CategoryBudgetItem
import com.example.ui.theme.CategoryIcons
import com.example.ui.theme.LocalFinanceColors
import com.example.util.CurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagerSheet(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSaveCategory: (
        existing: CategoryEntity?,
        name: String,
        iconKey: String,
        colorHex: Long,
        type: String,
        monthlyBudget: Double?
    ) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Categories",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Add, edit, or remove custom categories",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = {
                        editingCategory = null
                        showCreateDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("add_category_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val grouped = categories.groupBy { it.type }
            listOf(
                TransactionType.EXPENSE to "Expense Categories",
                TransactionType.INCOME to "Income Sources"
            ).forEach { (type, title) ->
                val list = grouped[type].orEmpty()
                if (list.isNotEmpty()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        list.forEach { cat ->
                            val color = CategoryIcons.colorFor(cat.colorHex)
                            CalmCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(color.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        FinanceIcon(cat.iconKey, cat.name, Modifier.size(22.dp), color)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            editingCategory = cat
                                            showCreateDialog = true
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit ${cat.name}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    if (list.size > 1) {
                                        IconButton(
                                            onClick = { onDeleteCategory(cat) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete ${cat.name}",
                                                tint = LocalFinanceColors.current.overspend,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }

    if (showCreateDialog) {
        CategoryEditDialog(
            existing = editingCategory,
            defaultType = TransactionType.EXPENSE,
            onDismiss = { showCreateDialog = false },
            onSave = { name, iconKey, colorHex, type, budget ->
                onSaveCategory(editingCategory, name, iconKey, colorHex, type, budget)
                showCreateDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryEditDialog(
    existing: CategoryEntity?,
    defaultType: String = TransactionType.EXPENSE,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, colorHex: Long, type: String, monthlyBudget: Double?) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "other") }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var colorHex by remember(existing) { mutableLongStateOf(existing?.colorHex ?: CategoryIcons.colorPalette.first()) }
    var type by remember(existing, defaultType) { mutableStateOf(existing?.type ?: defaultType) }
    var budgetText by remember(existing) {
        mutableStateOf(
            existing?.monthlyBudget?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "New Category" else "Edit Category",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (existing == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = type == TransactionType.EXPENSE,
                            onClick = { type = TransactionType.EXPENSE },
                            label = { Text("Expense") }
                        )
                        FilterChip(
                            selected = type == TransactionType.INCOME,
                            onClick = { type = TransactionType.INCOME },
                            label = { Text("Income") }
                        )
                    }
                }

                if (type == TransactionType.EXPENSE) {
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                budgetText = input
                            }
                        },
                        label = { Text("Monthly Budget (optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("Color", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryIcons.colorPalette.forEach { hex ->
                        val selected = hex == colorHex
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Text("Icon", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { showEmojiPicker = true }) { Text("Choose emoji") }
                    CategoryIcons.emojiFor(iconKey)?.let { Text(it, style = MaterialTheme.typography.headlineSmall) }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryIcons.allChoices.forEach { choice ->
                        val selected = choice.key == iconKey
                        Surface(
                            onClick = { iconKey = choice.key },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) Color(colorHex).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (selected) BorderStroke(1.5.dp, Color(colorHex)) else null,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                FinanceIcon(choice.key, choice.label, Modifier.size(22.dp),
                                    if (selected) Color(colorHex) else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name, iconKey, colorHex, type, budgetText.toDoubleOrNull())
                },
                enabled = name.trim().isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
    if (showEmojiPicker) {
        EmojiPickerDialog(
            selectedEmoji = CategoryIcons.emojiFor(iconKey),
            onSelect = { iconKey = "emoji:$it"; showEmojiPicker = false },
            onDismiss = { showEmojiPicker = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountEditDialog(
    existing: AccountEntity?,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, colorHex: Long, initialBalance: Double) -> Unit,
    onDelete: ((AccountEntity) -> Unit)? = null
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "bank") }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var colorHex by remember(existing) { mutableLongStateOf(existing?.colorHex ?: 0xFF0F766E) }
    var balanceText by remember(existing) {
        mutableStateOf(
            existing?.initialBalance?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "0"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "New Account" else "Edit Account",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account Name (e.g. Cash, Bank)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^-?\\d*\\.?\\d{0,2}$"))) {
                            balanceText = input
                        }
                    },
                    label = { Text("Starting Balance ($currencyCode)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Color", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryIcons.colorPalette.forEach { hex ->
                        val selected = hex == colorHex
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Text("Icon", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { showEmojiPicker = true }) { Text("Choose emoji") }
                    CategoryIcons.emojiFor(iconKey)?.let { Text(it, style = MaterialTheme.typography.headlineSmall) }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryIcons.accountChoices.forEach { choice ->
                        val selected = choice.key == iconKey
                        Surface(
                            onClick = { iconKey = choice.key },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) Color(colorHex).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (selected) BorderStroke(1.5.dp, Color(colorHex)) else null,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                FinanceIcon(choice.key, choice.label, Modifier.size(22.dp),
                                    if (selected) Color(colorHex) else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = {
                            onDelete(existing)
                            onDismiss()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = LocalFinanceColors.current.overspend,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Account", color = LocalFinanceColors.current.overspend)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name, iconKey, colorHex, balanceText.toDoubleOrNull() ?: 0.0)
                },
                enabled = name.trim().isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
    if (showEmojiPicker) {
        EmojiPickerDialog(
            selectedEmoji = CategoryIcons.emojiFor(iconKey),
            onSelect = { iconKey = "emoji:$it"; showEmojiPicker = false },
            onDismiss = { showEmojiPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountManagerSheet(
    accounts: List<AccountWithBalance>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSaveAccount: (AccountEntity?, String, String, Long, Double) -> Unit,
    onDeleteAccount: (AccountEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Accounts",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(
                    onClick = {
                        editingAccount = null
                        showEditDialog = true
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }

            accounts.forEach { item ->
                val acct = item.account
                val color = CategoryIcons.colorFor(acct.colorHex)
                CalmCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(color),
                            contentAlignment = Alignment.Center
                        ) {
                            FinanceIcon(acct.iconKey, acct.name, Modifier.size(22.dp), Color.White)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acct.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                CurrencyFormatter.format(item.balance, currencyCode),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            editingAccount = acct
                            showEditDialog = true
                        }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit ${acct.name}")
                        }
                        if (accounts.size > 1) {
                            IconButton(onClick = { onDeleteAccount(acct) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete ${acct.name}",
                                    tint = LocalFinanceColors.current.overspend
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        AccountEditDialog(
            existing = editingAccount,
            currencyCode = currencyCode,
            onDismiss = { showEditDialog = false },
            onSave = { name, iconKey, colorHex, balance ->
                onSaveAccount(editingAccount, name, iconKey, colorHex, balance)
                showEditDialog = false
            },
            onDelete = if (accounts.size > 1 && editingAccount != null) {
                { onDeleteAccount(it) }
            } else null
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetManagerSheet(
    overallBudget: Double,
    categoryBudgets: List<CategoryBudgetItem>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSaveOverallBudget: (Double) -> Unit,
    onSaveCategoryBudget: (CategoryEntity, Double?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var overallText by remember(overallBudget) {
        mutableStateOf(
            if (overallBudget <= 0.0) ""
            else if (overallBudget % 1.0 == 0.0) overallBudget.toLong().toString()
            else overallBudget.toString()
        )
    }

    var editingCategoryBudget by remember { mutableStateOf<CategoryBudgetItem?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Monthly Budgets",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Progress bars turn orange at 80% and coral red at 100%.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            CalmCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Overall Monthly Budget ($currencyCode)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = overallText,
                            onValueChange = { input ->
                                if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                    overallText = input
                                }
                            },
                            placeholder = { Text("e.g. 6500") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onSaveOverallBudget(overallText.toDoubleOrNull() ?: 0.0) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text("Set")
                        }
                    }
                }
            }

            Text(
                text = "Per-Category Budgets",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            categoryBudgets.forEach { item ->
                val color = CategoryIcons.colorFor(item.category.colorHex)
                CalmCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { editingCategoryBudget = item }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                FinanceIcon(item.category.iconKey, item.category.name, Modifier.size(20.dp), color)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.category.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (item.budget != null) {
                                        "${CurrencyFormatter.format(item.spentThisMonth, currencyCode)} of ${CurrencyFormatter.format(item.budget, currencyCode)}"
                                    } else {
                                        "${CurrencyFormatter.format(item.spentThisMonth, currencyCode)} spent • Tap to set limit"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (item.budget != null) "${(item.ratio * 100).toInt()}%" else "Set",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    item.budget == null -> MaterialTheme.colorScheme.primary
                                    item.ratio >= 1f -> LocalFinanceColors.current.overspend
                                    item.ratio >= 0.8f -> LocalFinanceColors.current.warning
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                        }

                        if (item.budget != null) {
                            BudgetProgressBar(ratio = item.ratio)
                        }
                    }
                }
            }
        }
    }

    editingCategoryBudget?.let { target ->
        var amountInput by remember(target) {
            mutableStateOf(
                target.budget?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""
            )
        }
        AlertDialog(
            onDismissRequest = { editingCategoryBudget = null },
            title = { Text("${target.category.name} Budget") },
            text = {
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            amountInput = input
                        }
                    },
                    label = { Text("Monthly limit ($currencyCode)") },
                    placeholder = { Text("Leave blank to remove limit") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCategoryBudget(target.category, amountInput.toDoubleOrNull())
                        editingCategoryBudget = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCategoryBudget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
