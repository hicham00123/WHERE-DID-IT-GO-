package com.example.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.ui.components.RoamingPuppy
import com.example.ui.components.PuppyStyle
import com.example.ui.components.PuppyMessage
import com.example.ui.components.CompanionConfig
import com.example.ui.components.CompanionMood
import com.example.ui.components.PuppyPersonality
import com.example.ui.components.CompanionBackdrop
import com.example.ui.components.CompanionBackdropStyle
import com.example.ui.components.InlineVoiceRecognizer
import com.example.ui.components.InlineRecognitionResult
import com.example.ui.screens.CompanionStudio
import com.example.ui.screens.FinancialNewsSheet
import com.example.util.FinancialNews
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.components.rememberPuppySpeaker
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.delay
import com.example.util.AssistantCommand
import com.example.util.AssistantCommands
import com.example.util.AssistantLanguage
import com.example.util.FinanceUiText
import com.example.util.VoiceTransactionParser
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.CurrencyFormatter
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.components.AccountEditDialog
import com.example.ui.components.AccountManagerSheet
import com.example.ui.components.BudgetManagerSheet
import com.example.ui.components.CategoryEditDialog
import com.example.ui.components.CategoryManagerSheet
import com.example.ui.components.QuickAddSheet
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.DetailTarget
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalFinanceColors
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TRANSACTIONS("Transactions", Icons.Rounded.SwapHoriz, Icons.Outlined.SwapHoriz),
    ANALYTICS("Analytics", Icons.Rounded.DonutLarge, Icons.Outlined.DonutLarge),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

private sealed class AppSubScreen {
    data object None : AppSubScreen()
    data object SearchHistory : AppSubScreen()
    data object Debts : AppSubScreen()
    data class Detail(val target: DetailTarget) : AppSubScreen()
}

private fun AssistantCommand.isFinancialMutation(): Boolean = when (this) {
    is AssistantCommand.Transfer, is AssistantCommand.Expense, is AssistantCommand.AddCategory,
    is AssistantCommand.AdjustAccount, is AssistantCommand.RemoveAccount, is AssistantCommand.ReassignTransaction,
    is AssistantCommand.ReduceTransaction, is AssistantCommand.RemoveDebt, is AssistantCommand.RemoveTransaction,
    is AssistantCommand.Repay, is AssistantCommand.AddDebt -> true
    else -> false
}

@Composable
fun WhereDidItGoApp(
    viewModel: ExpenseViewModel,
    uiState: ExpenseUiState
) {
    var showAssistant by remember { mutableStateOf(false) }
    var assistantInput by remember { mutableStateOf("") }
    var assistantHint by remember { mutableStateOf("") }
    var pendingAccountRemoval by remember { mutableStateOf<AccountEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val assistantPrefs = remember(context) { context.getSharedPreferences("money_assistant", android.content.Context.MODE_PRIVATE) }
    var shortcuts by remember(assistantPrefs) { mutableStateOf(com.example.util.AssistantShortcuts.load(assistantPrefs)) }
    var assistantLanguage by remember { mutableStateOf(AssistantLanguage.fromName(assistantPrefs.getString("language", null))) }
    var companionConfig by remember { mutableStateOf(CompanionConfig.load(assistantPrefs)) }
    var showCompanionStudio by rememberSaveable { mutableStateOf(false) }
    var showFinanceNews by remember { mutableStateOf(false) }
    var newsItems by remember { mutableStateOf(FinancialNews.cached(assistantPrefs)) }
    var newsLoading by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var puppyRoaming by remember { mutableStateOf(assistantPrefs.getBoolean("puppy_roaming", true)) }
    var puppyVoice by remember { mutableStateOf(assistantPrefs.getBoolean("puppy_voice", true)) }
    var puppyInsights by remember { mutableStateOf(assistantPrefs.getBoolean("puppy_insights", true)) }
    val puppySpeaker = rememberPuppySpeaker(context, puppyVoice)
    val inlineVoiceRecognizer = remember(context) { InlineVoiceRecognizer(context) }
    var puppyListening by remember { mutableStateOf(false) }
    var inlineVoiceStatus by remember { mutableStateOf("") }
    var inlineVoiceResult by remember { mutableStateOf<Pair<Long, InlineRecognitionResult>?>(null) }
    var inlineVoiceCorrection by remember { mutableStateOf<String?>(null) }
    var inlineFollowupKey by remember { mutableIntStateOf(0) }
    var pendingVoiceAction by remember { mutableStateOf<String?>(null) }
    var pendingVoiceContext by remember { mutableStateOf<String?>(null) }
    var puppyMessage by remember { mutableStateOf<PuppyMessage?>(null) }
    fun startInlineRecognition() {
        puppyMessage = null
        inlineVoiceStatus = ""
        inlineVoiceCorrection = null
        puppySpeaker.stop()
        inlineVoiceRecognizer.start(
            languageTag = assistantLanguage.locale,
            languageCandidates = AssistantLanguage.recognitionLanguageTags,
            onListening = { puppyListening = it },
            onPartialResult = { partial -> inlineVoiceStatus = "Listening: $partial" },
            onResult = { recognized -> inlineVoiceResult = ((inlineVoiceResult?.first ?: 0L) + 1L) to recognized },
            onError = { message ->
                inlineVoiceStatus = message
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
        )
    }
    val voicePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startInlineRecognition()
        else {
            inlineVoiceStatus = "Microphone permission is needed for voice commands."
            scope.launch { snackbarHostState.showSnackbar(inlineVoiceStatus) }
        }
    }
    fun startInlineListening() {
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) startInlineRecognition() else voicePermission.launch(android.Manifest.permission.RECORD_AUDIO)
    }
    fun toggleInlineListening() {
        if (puppyListening) {
            inlineVoiceRecognizer.stop()
            puppyListening = false
            pendingVoiceAction = null
            pendingVoiceContext = null
            inlineVoiceStatus = "Listening stopped"
        } else startInlineListening()
    }
    DisposableEffect(inlineVoiceRecognizer, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                inlineVoiceRecognizer.stop()
                puppyListening = false
                pendingVoiceAction = null
                pendingVoiceContext = null
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); inlineVoiceRecognizer.stop() }
    }
    LaunchedEffect(inlineVoiceStatus, puppyListening, inlineVoiceCorrection) {
        val message = inlineVoiceStatus
        if (message.isNotBlank() && inlineVoiceCorrection == null && !puppyListening && pendingVoiceAction == null && pendingVoiceContext == null) {
            delay(4000)
            if (inlineVoiceStatus == message && inlineVoiceCorrection == null && !puppyListening) inlineVoiceStatus = ""
        }
    }
    var companionMood by remember { mutableStateOf(CompanionMood.IDLE) }
    val puppyAnchorBounds = remember { mutableMapOf<String, Rect>() }
    var companionTravelTarget by remember { mutableStateOf<Offset?>(null) }
    var companionTransactionIds by remember { mutableStateOf<Set<Long>?>(null) }
    var companionReactionKey by remember { mutableIntStateOf(0) }
    fun puppySay(message: String, reportAction: Boolean = false) {
        puppyMessage = PuppyMessage(System.nanoTime(), message, reportAction)
        if (!reportAction) puppySpeaker.speak(message, assistantLanguage, companionConfig)
    }
    LaunchedEffect(uiState.isLoading, uiState.allTransactions) {
        if (!uiState.isLoading) {
            val transactions = uiState.allTransactions.filter { !it.transaction.isSample && it.transaction.id != 0L }
            val currentIds = transactions.mapTo(mutableSetOf()) { it.transaction.id }
            val knownIds = companionTransactionIds
            if (knownIds == null) {
                companionTransactionIds = currentIds
            } else {
                val latestNew = transactions.filter { it.transaction.id !in knownIds }
                    .maxWithOrNull(compareBy<com.example.ui.TransactionWithCategory> { it.transaction.dateEpochDay }
                        .thenBy { it.transaction.createdAtMillis }.thenBy { kotlin.math.abs(it.transaction.id) })
                companionTransactionIds = currentIds
                if (latestNew != null) {
                    val transaction = latestNew.transaction
                    companionMood = when (transaction.type) {
                        TransactionType.INCOME, TransactionType.DEBT_IN -> CompanionMood.HAPPY
                        TransactionType.EXPENSE, TransactionType.DEBT_OUT -> CompanionMood.ANGRY
                        else -> CompanionMood.IDLE
                    }
                    val averageIncome = uiState.monthlyTrend.takeLast(6).map { it.income }.average()
                        .takeIf { it.isFinite() } ?: 0.0
                    val recentCategoryCount = uiState.allTransactions.count { item ->
                        val prior = item.transaction
                        !prior.isSample && prior.type == TransactionType.EXPENSE &&
                            prior.categoryId == transaction.categoryId &&
                            prior.dateEpochDay >= DateUtils.todayEpochDay() - 30
                    }
                    val reaction = PuppyPersonality.reaction(
                        prefs = assistantPrefs,
                        language = assistantLanguage,
                        categoryName = latestNew.category?.name,
                        accountName = latestNew.account?.name,
                        type = transaction.type,
                        amount = transaction.amount,
                        balance = uiState.totalAccountsBalance,
                        averageIncome = averageIncome,
                        recentCategoryCount = recentCategoryCount
                    )
                    puppySay(reaction)
                    companionTravelTarget = puppyAnchorBounds["category:${transaction.categoryId}"]?.let { bounds ->
                        bounds.topLeft + Offset(bounds.width * .5f, bounds.height * .3f)
                    } ?: transaction.accountId?.let { id ->
                        puppyAnchorBounds["account:$id"]?.let { bounds ->
                            bounds.topLeft + Offset(bounds.width * .5f, bounds.height * .3f)
                        }
                    }
                    companionReactionKey++
                }
            }
        }
    }
    LaunchedEffect(companionReactionKey) {
        if (companionReactionKey > 0) {
            val reaction = companionReactionKey
            delay(3600)
            if (companionReactionKey == reaction) companionMood = CompanionMood.IDLE
        }
    }
    fun openFinanceNews() {
        puppyMessage = null; showFinanceNews = true
        scope.launch {
            newsLoading = true
            try { newsItems = FinancialNews.refresh(assistantPrefs) } finally { newsLoading = false }
        }
    }
    LaunchedEffect(companionConfig.news, uiState.isLoading, lifecycle) {
        if (companionConfig.news && !uiState.isLoading) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            delay(30000)
            while (true) {
                newsItems = FinancialNews.refresh(assistantPrefs)
                if (!puppyListening && !showAssistant && !showCompanionStudio && !showFinanceNews && puppyMessage == null) {
                    val nextIndex = assistantPrefs.getInt("finance_news_index", 0)
                    val headline = newsItems.getOrNull(if (newsItems.isEmpty()) 0 else nextIndex % newsItems.size)
                    if (headline != null) {
                        puppyMessage = PuppyMessage(System.nanoTime(), headline.title, newsAction = true)
                        assistantPrefs.edit().putInt("finance_news_index", (nextIndex + 1) % newsItems.size).apply()
                    }
                }
                delay(180000)
            }
        }
    }
    LaunchedEffect(uiState.isLoading, puppyInsights) {
        if (!uiState.isLoading && puppyInsights) {
            delay(2200)
            val today = DateUtils.todayEpochDay().toString()
            if (assistantPrefs.getString("last_puppy_insight", "") != today) {
                val month = uiState.monthlyTrend.lastOrNull()
                val currency = uiState.preferences.currencyCode
                val earned = FinanceUiText.money(month?.income ?: 0.0, currency, assistantLanguage)
                val spent = FinanceUiText.money(month?.spent ?: 0.0, currency, assistantLanguage)
                val hasEntries = uiState.allTransactions.any { !it.transaction.isSample && it.transaction.id > 0 }
                val prompt = when {
                    assistantLanguage == AssistantLanguage.FRENCH -> if (hasEntries) "Ce mois-ci, vous avez gagné $earned et dépensé $spent. Voir le rapport ?" else "Voulez-vous voir votre rapport mensuel ?"
                    assistantLanguage == AssistantLanguage.ARABIC -> if (hasEntries) "هذا الشهر ربحت $earned وأنفقت $spent. هل تريد عرض التقرير؟" else "هل تريد عرض تقرير الشهر؟"
                    assistantLanguage == AssistantLanguage.DARIJA -> if (hasEntries) "هاد الشهر دخلتي $earned وصرفتي $spent. بغيتي تشوف التقرير؟" else "بغيتي تشوف تقرير الشهر؟"
                    FinanceUiText.isArabic(assistantLanguage) -> if (hasEntries) "هذا الشهر ربحت $earned وأنفقت $spent. هل تريد عرض التقرير؟" else "هل تريد عرض تقرير الشهر؟"
                    else -> if (hasEntries) "This month you earned $earned and spent $spent. Want to see your report?" else "Want to check your monthly report?"
                }
                puppySay(prompt, reportAction = true)
                assistantPrefs.edit().putString("last_puppy_insight", today).apply()
            }
        }
    }
    val financeColors = LocalFinanceColors.current

    var activeTab by remember { mutableStateOf(MainTab.TRANSACTIONS) }
    var subScreen by remember { mutableStateOf<AppSubScreen>(AppSubScreen.None) }

    // Quick-entry sheet state (supports drag-and-drop prefill + direct add + editing)
    var showQuickAddSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var receiptTransactionId by remember { mutableStateOf<Long?>(null) }
    var quickAddInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var quickAddInitialCategoryId by remember { mutableStateOf<Long?>(null) }
    var quickAddInitialAccountId by remember { mutableStateOf<Long?>(null) }
    var quickAddInitialToAccountId by remember { mutableStateOf<Long?>(null) }

    // Management sheets & quick-create dialogs
    var showCategoryManager by remember { mutableStateOf(false) }
    var showAccountManager by remember { mutableStateOf(false) }
    var showBudgetManager by remember { mutableStateOf(false) }
    var focusedDebtId by remember { mutableStateOf<Long?>(null) }
    var quickCreateCategoryType by remember { mutableStateOf<String?>(null) }
    var editingCategoryDirectly by remember { mutableStateOf<CategoryEntity?>(null) }
    var showQuickCreateAccount by remember { mutableStateOf(false) }
    var editingAccountDirectly by remember { mutableStateOf<AccountEntity?>(null) }

    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    val csvCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingCsvContent
        pendingCsvContent = null
        if (uri != null && content != null) {
            scope.launch {
                val success = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                if (success) {
                    snackbarHostState.showSnackbar("CSV exported successfully")
                } else {
                    Toast.makeText(context, "Could not save CSV file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun openDebtForPayment(transactionId: Long) {
        val movement = -transactionId
        focusedDebtId = if (movement % 2L == 1L) (movement + 1L) / 2L else
            uiState.debts.firstOrNull { summary -> summary.payments.any { it.id == movement / 2L } }?.debt?.id
        activeTab = MainTab.TRANSACTIONS
        subScreen = AppSubScreen.Debts
    }

    fun openQuickAdd(
        type: String = TransactionType.EXPENSE,
        categoryId: Long? = null,
        accountId: Long? = null,
        toAccountId: Long? = null,
        editing: TransactionEntity? = null
    ) {
        if (editing != null && editing.id < 0) {
            openDebtForPayment(editing.id)
            return
        }
        editingTransaction = editing
        quickAddInitialType = editing?.type ?: type
        quickAddInitialCategoryId = editing?.categoryId ?: categoryId
        quickAddInitialAccountId = editing?.accountId ?: accountId
        quickAddInitialToAccountId = editing?.toAccountId ?: toAccountId
        showQuickAddSheet = true
    }

    fun openReceipt(tx: TransactionEntity) {
        if (tx.id < 0) openDebtForPayment(tx.id)
        else receiptTransactionId = tx.id
    }

    fun deleteWithUndo(tx: TransactionEntity) {
        if (tx.id < 0) {
            openDebtForPayment(tx.id)
            return
        }
        viewModel.deleteTransaction(tx)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Transaction deleted",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDeleteTransaction()
            }
        }
    }

    fun parseAssistant(raw: String): Pair<String, AssistantCommand> {
        val resolved = shortcuts[AssistantCommands.shortcutKey(raw)] ?: raw
        val command = AssistantCommands.parse(resolved, uiState.accounts.map { it.account }, uiState.expenseCategories,
            uiState.incomeCategories, uiState.debts.map { it.debt to it.remaining },
            focusedDebtId = focusedDebtId,
            transactions = uiState.allTransactions.map { it.transaction })
        return resolved to command
    }
    fun editVoiceCorrection() {
        assistantInput = inlineVoiceCorrection.orEmpty()
        assistantHint = "Correct what I heard, then run the command."
        inlineVoiceCorrection = null
        inlineVoiceStatus = ""
        showAssistant = true
    }
    fun runAssistant(raw: String, fromInlineVoice: Boolean = false) {
        val (resolved, command) = parseAssistant(raw)
        showAssistant = false
        fun notify(message: String) {
            if (fromInlineVoice) {
                inlineVoiceStatus = message
                if (puppyVoice) puppySpeaker.speak(message, assistantLanguage, companionConfig)
            } else puppySay(message)
            scope.launch { snackbarHostState.showSnackbar(message) }
        }
        when (command) {
            is AssistantCommand.AdjustAccount -> viewModel.recordAccountAdjustment(command.amount, command.category, command.account) { entry ->
                if (entry == null) notify("Could not adjust the account")
                else scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        "${if (command.increase) "Added to" else "Removed from"} ${command.account.name}: ${CurrencyFormatter.format(command.amount, uiState.preferences.currencyCode)}",
                        "Undo", duration = SnackbarDuration.Long)
                    if (result == SnackbarResult.ActionPerformed) viewModel.removeAssistantEntry(entry) { restored ->
                        notify(if (restored) "Adjustment undone" else "Could not undo the adjustment")
                    }
                }
            }
            is AssistantCommand.RemoveAccount -> pendingAccountRemoval = command.account
            is AssistantCommand.ReassignTransaction -> viewModel.reassignAssistantTransaction(command.transaction, command.account.id) { success ->
                if (!success) notify("Could not move the transaction")
                else scope.launch {
                    val result = snackbarHostState.showSnackbar("Transaction moved to ${command.account.name}", "Undo", duration = SnackbarDuration.Long)
                    val oldAccount = command.transaction.accountId
                    if (result == SnackbarResult.ActionPerformed && oldAccount != null)
                        viewModel.reassignAssistantTransaction(command.transaction, oldAccount) { undone ->
                            notify(if (undone) "Move undone" else "Could not undo the move")
                        }
                }
            }
            is AssistantCommand.AddDebt -> viewModel.addDebt(command.person, command.direction, command.amount,
                command.account.id, DateUtils.todayEpochDay(), "", command.moveMoney, null) { success ->
                notify(if (success) "Debt recorded for ${command.person}" else "Debt could not be recorded")
            }
            is AssistantCommand.AddCategory -> viewModel.recordAssistantEntry(command.amount, command.category, command.account) { entry ->
                if (entry == null) notify("Could not record the transaction")
                else {
                    val message = "Added ${CurrencyFormatter.format(entry.amount, uiState.preferences.currencyCode)} to ${command.category.name}"
                    if (fromInlineVoice) {
                        inlineVoiceStatus = message
                        if (puppyVoice) puppySpeaker.speak(message, assistantLanguage, companionConfig)
                    } else puppySay(message)
                    scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        "Added ${com.example.util.CurrencyFormatter.format(entry.amount, uiState.preferences.currencyCode)} to ${command.category.name} · ${command.account.name}",
                        "Undo", duration = SnackbarDuration.Long)
                    if (result == SnackbarResult.ActionPerformed) viewModel.removeAssistantEntry(entry) { removed ->
                        notify(if (removed) "Transaction undone" else "Could not undo the transaction")
                    }
                    }
                }
            }
            is AssistantCommand.ReduceTransaction -> viewModel.reduceTransaction(command.transaction, command.amount) { success ->
                if (!success) notify("Transaction changed. Please try again.")
                else {
                    val message = "Removed ${CurrencyFormatter.format(command.amount, uiState.preferences.currencyCode)} from the latest matching transaction"
                    if (fromInlineVoice) {
                        inlineVoiceStatus = message
                        if (puppyVoice) puppySpeaker.speak(message, assistantLanguage, companionConfig)
                    } else puppySay(message)
                    scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        "Removed ${com.example.util.CurrencyFormatter.format(command.amount, uiState.preferences.currencyCode)} from the latest matching transaction",
                        "Undo", duration = SnackbarDuration.Long)
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoReduction(command.transaction, command.amount) { restored ->
                        notify(if (restored) "Change undone" else "Could not undo the change")
                    }
                    }
                }
            }
            is AssistantCommand.Transfer -> {
                val message = "Transfer recorded in app"
                viewModel.saveTransaction(null, command.amount, TransactionType.TRANSFER, command.categoryId,
                    command.from.id, command.to.id, "Transfer", DateUtils.todayEpochDay(), onSaved = { saved ->
                        if (fromInlineVoice) {
                            inlineVoiceStatus = message
                            if (puppyVoice) puppySpeaker.speak(message, assistantLanguage, companionConfig)
                        } else puppySay(message)
                        scope.launch {
                            val result = snackbarHostState.showSnackbar(message, "Undo", duration = SnackbarDuration.Long)
                            if (result == SnackbarResult.ActionPerformed) viewModel.deleteTransaction(saved)
                        }
                    })
            }
            is AssistantCommand.Expense -> with(command.entry) {
                val message = if (type == TransactionType.INCOME) "Income recorded" else "Expense recorded"
                viewModel.saveTransaction(null, amount, type, categoryId, accountId, toAccountId, note, dateEpochDay, timeMinutes,
                    onSaved = { saved ->
                        if (fromInlineVoice) {
                            inlineVoiceStatus = message
                            if (puppyVoice) puppySpeaker.speak(message, assistantLanguage, companionConfig)
                        } else puppySay(message)
                        scope.launch {
                            val result = snackbarHostState.showSnackbar(message, "Undo", duration = SnackbarDuration.Long)
                            if (result == SnackbarResult.ActionPerformed) viewModel.deleteTransaction(saved)
                        }
                    })
            }
            is AssistantCommand.RemoveDebt -> viewModel.removeDebtWithSnapshot(command.debt.id) { snapshot ->
                if (snapshot == null) notify("Debt could not be removed")
                else scope.launch {
                    val result = snackbarHostState.showSnackbar("Debt removed", "Undo", duration = SnackbarDuration.Long)
                    if (result == SnackbarResult.ActionPerformed) viewModel.restoreDebt(snapshot) { restored ->
                        notify(if (restored) "Debt restored" else "Debt could not be restored")
                    }
                }
            }
            is AssistantCommand.RemoveTransaction -> {
                val tx = command.transaction
                viewModel.deleteTransaction(tx)
                scope.launch {
                    val result = snackbarHostState.showSnackbar("Transaction removed", "Undo", duration = SnackbarDuration.Long)
                    if (result == SnackbarResult.ActionPerformed) viewModel.restoreTransaction(tx)
                }
            }
            is AssistantCommand.Repay -> viewModel.payDebt(command.debt.id, command.amount, command.account.id,
                DateUtils.todayEpochDay(), null) { success -> notify(if (success) "Repayment recorded" else "Repayment could not be recorded") }
            AssistantCommand.Debts -> { activeTab = MainTab.TRANSACTIONS; focusedDebtId = null; subScreen = AppSubScreen.Debts }
            AssistantCommand.Analytics -> { activeTab = MainTab.ANALYTICS; subScreen = AppSubScreen.None }
            AssistantCommand.History -> { subScreen = AppSubScreen.SearchHistory }
            AssistantCommand.Settings -> { activeTab = MainTab.SETTINGS; subScreen = AppSubScreen.None }
            AssistantCommand.Transactions -> { activeTab = MainTab.TRANSACTIONS; subScreen = AppSubScreen.None }
            AssistantCommand.FinanceNews -> openFinanceNews()
            AssistantCommand.CompanionStudio -> showCompanionStudio = true
            AssistantCommand.VoiceInput -> startInlineListening()
            AssistantCommand.QuickAdd -> openQuickAdd()
            AssistantCommand.AccountManager -> showAccountManager = true
            AssistantCommand.CategoryManager -> showCategoryManager = true
            AssistantCommand.BudgetManager -> showBudgetManager = true
            AssistantCommand.Help -> {
                assistantInput = ""
                assistantHint = "Try: open settings, open analytics, show history, manage budgets, add a transaction, or show my balance."
                showAssistant = true
            }
            is AssistantCommand.Balance -> {
                val balance = command.account?.let { account -> uiState.accounts.firstOrNull { it.account.id == account.id }?.balance }
                    ?: uiState.totalAccountsBalance
                notify("${command.account?.name ?: "Total balance"}: ${com.example.util.CurrencyFormatter.format(balance, uiState.preferences.currencyCode)}")
            }
            is AssistantCommand.Clarify -> {
                if (fromInlineVoice) {
                    pendingVoiceContext = resolved
                    inlineVoiceStatus = command.message
                    scope.launch { snackbarHostState.showSnackbar(command.message) }
                    if (puppyVoice) {
                        puppySpeaker.speak(command.message, assistantLanguage, companionConfig,
                            onFinished = { inlineFollowupKey++ })
                    } else scope.launch { delay(600); inlineFollowupKey++ }
                } else {
                    puppySay(command.message)
                    assistantInput = resolved; assistantHint = command.message; showAssistant = true
                }
            }
        }
    }

    LaunchedEffect(inlineVoiceResult) {
        val result = inlineVoiceResult ?: return@LaunchedEffect
        inlineVoiceResult = null
        val previousAction = pendingVoiceAction
        val previousContext = pendingVoiceContext
        val candidates = result.second.hypotheses.mapNotNull { hypothesis ->
            val corrected = VoiceTransactionParser.correctSpokenAdd(hypothesis.text).trim()
            corrected.takeIf(String::isNotBlank)?.let { hypothesis to it }
        }
        if (candidates.isEmpty()) return@LaunchedEffect

        val actionCandidate = if (previousAction == null && previousContext == null)
            candidates.firstOrNull { VoiceTransactionParser.spokenAction(it.second) != null } else null
        if (actionCandidate != null) {
            val spokenAction = VoiceTransactionParser.spokenAction(actionCandidate.second) ?: return@LaunchedEffect
            pendingVoiceAction = spokenAction
            inlineVoiceStatus = "Say the amount, item, and account."
            if (puppyVoice) {
                puppySpeaker.speak("Tell me the amount, item and account.", assistantLanguage, companionConfig,
                    onFinished = { inlineFollowupKey++ })
            } else scope.launch { delay(600); inlineFollowupKey++ }
            return@LaunchedEffect
        }

        data class ParsedCandidate(
            val hypothesis: com.example.ui.components.SpeechHypothesis,
            val transcript: String,
            val fullCommand: String,
            val command: AssistantCommand
        )
        val parsedCandidates = candidates.map { (hypothesis, transcript) ->
            val fullCommand = when {
                previousContext != null -> "$previousContext $transcript"
                previousAction != null -> {
                    val optionalAction = if (previousAction == "add") "|ad(?:\\s+only)?" else ""
                    val prefix = Regex("^\\s*(?:${Regex.escape(previousAction)}$optionalAction)(?=\\s|$)", RegexOption.IGNORE_CASE)
                    val details = prefix.find(transcript)?.let { transcript.substring(it.range.last + 1).trim() } ?: transcript
                    "$previousAction $details"
                }
                else -> transcript
            }
            val (_, command) = parseAssistant(fullCommand)
            ParsedCandidate(hypothesis, transcript, fullCommand, command)
        }
        val actionable = parsedCandidates.filter { it.command !is AssistantCommand.Clarify }
        val selected = actionable.firstOrNull() ?: parsedCandidates.first()
        val ambiguousMeanings = actionable.map { it.command }.distinct().size > 1
        val lowConfidence = selected.hypothesis.confidence?.let { it < 0.45f } == true
        val involvesMoney = actionable.any { it.command.isFinancialMutation() }
        if ((ambiguousMeanings || lowConfidence) && involvesMoney) {
            pendingVoiceAction = null
            pendingVoiceContext = null
            inlineVoiceCorrection = selected.fullCommand
            inlineVoiceStatus = if (ambiguousMeanings) {
                "I heard different versions. Tap here to correct: ${selected.transcript}"
            } else {
                "I may have misheard: ${selected.transcript}. Tap here to correct."
            }
            val reviewMessage = "I want to check what I heard before changing your money."
            scope.launch {
                val result = snackbarHostState.showSnackbar(reviewMessage, "Edit", duration = SnackbarDuration.Long)
                if (result == SnackbarResult.ActionPerformed) editVoiceCorrection()
            }
            return@LaunchedEffect
        }

        pendingVoiceAction = null
        pendingVoiceContext = null
        inlineVoiceStatus = "Processing…"
        runAssistant(selected.fullCommand, fromInlineVoice = true)
    }
    LaunchedEffect(inlineFollowupKey) {
        if (inlineFollowupKey > 0 && (pendingVoiceAction != null || pendingVoiceContext != null)) {
            delay(300)
            startInlineListening()
        }
    }

    val inheritedLayoutDirection = LocalLayoutDirection.current
    val appLayoutDirection = when {
        FinanceUiText.isArabic(assistantLanguage) -> LayoutDirection.Rtl
        assistantLanguage == AssistantLanguage.SYSTEM -> inheritedLayoutDirection
        else -> LayoutDirection.Ltr
    }
    CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        if (companionConfig.backdrop != CompanionBackdropStyle.CLASSIC) {
            CompanionBackdrop(companionConfig.backdrop, Modifier.fillMaxSize(), subtle = true,
                light = MaterialTheme.colorScheme.background.luminance() > .5f)
        }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = if (companionConfig.backdrop == CompanionBackdropStyle.CLASSIC) MaterialTheme.colorScheme.background else Color.Transparent,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState, modifier = Modifier.padding(bottom = 72.dp)) { data ->
                    Surface(shape = androidx.compose.foundation.shape.CircleShape, color = androidx.compose.ui.graphics.Color(0xFF111113)) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(androidx.compose.material.icons.Icons.Rounded.Check, contentDescription = null,
                                tint = androidx.compose.ui.graphics.Color(0xFF54DAB3), modifier = Modifier.size(16.dp))
                            Text(data.visuals.message, color = androidx.compose.ui.graphics.Color.White,
                                style = MaterialTheme.typography.bodyMedium)
                            data.visuals.actionLabel?.let { label ->
                                androidx.compose.material3.TextButton(onClick = { data.performAction() }) { Text(label) }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab && subScreen == AppSubScreen.None
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        activeTab = tab
                                        focusedDebtId = null
                                        subScreen = AppSubScreen.None
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = FinanceUiText.label(tab.label, assistantLanguage)
                                        )
                                    },
                                    label = { Text(FinanceUiText.label(tab.label, assistantLanguage)) },
                                    modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = subScreen to activeTab,
                            transitionSpec = { (fadeIn(tween(140)) togetherWith fadeOut(tween(100))).using(null) },
                            label = "main_screen_transition"
                        ) { (currentSub, currentTab) ->
                            when (currentSub) {
                                AppSubScreen.Debts -> com.example.ui.screens.DebtScreen(
                                    state = uiState, focusedDebtId = focusedDebtId,
                                    onBack = { subScreen = AppSubScreen.None; focusedDebtId = null },
                                    onAdd = viewModel::addDebt,
                                    onPay = viewModel::payDebt,
                                    onDelete = viewModel::deleteDebt,
                                    onDeletePayment = viewModel::deleteDebtPayment
                                )
                                is AppSubScreen.SearchHistory -> {
                                    HistoryScreen(
                                        state = uiState,
                                        onBack = { subScreen = AppSubScreen.None },
                                        onSearchChange = viewModel::updateHistorySearch,
                                        onTypeFilterChange = viewModel::updateHistoryType,
                                        onCategoryFilterChange = viewModel::updateHistoryCategory,
                                        onDateFilterChange = viewModel::updateHistoryDateFilter,
                                        onEditTransaction = { openReceipt(it) },
                                        onDeleteTransaction = { deleteWithUndo(it) }
                                    )
                                }

                                is AppSubScreen.Detail -> {
                                    DetailScreen(
                                        target = currentSub.target,
                                        state = uiState,
                                        onBack = { subScreen = AppSubScreen.None },
                                        onSelectMonth = viewModel::selectMonth,
                                        onRecordForCategory = { cat ->
                                            openQuickAdd(
                                                type = cat.type,
                                                categoryId = cat.id
                                            )
                                        },
                                        onRecordForAccount = { acct, type ->
                                            openQuickAdd(
                                                type = type,
                                                accountId = acct.id
                                            )
                                        },
                                        onEditCategory = { editingCategoryDirectly = it },
                                        onEditAccount = { editingAccountDirectly = it },
                                        onOpenBudgets = { showBudgetManager = true },
                                        onEditTransaction = { openReceipt(it) },
                                        onDeleteTransaction = { deleteWithUndo(it) }
                                    )
                                }

                                AppSubScreen.None -> {
                                    when (currentTab) {
                                        MainTab.TRANSACTIONS -> HomeScreen(
                                            state = uiState,
                                            onOpenAnalytics = { activeTab = MainTab.ANALYTICS },
                                            onQuickAddClick = { openQuickAdd(TransactionType.EXPENSE) },
                                            onOpenSearchHistory = { subScreen = AppSubScreen.SearchHistory },
                                            onDragAccountToExpense = { acct, cat ->
                                                openQuickAdd(
                                                    type = TransactionType.EXPENSE,
                                                    categoryId = cat.id,
                                                    accountId = acct.id
                                                )
                                            },
                                            onDragIncomeToAccount = { cat, acct ->
                                                openQuickAdd(
                                                    type = TransactionType.INCOME,
                                                    categoryId = cat.id,
                                                    accountId = acct.id
                                                )
                                            },
                                            onDragAccountToAccount = { fromAcct, toAcct ->
                                                openQuickAdd(
                                                    type = TransactionType.TRANSFER,
                                                    accountId = fromAcct.id,
                                                    toAccountId = toAcct.id
                                                )
                                            },
                                            onOpenCategoryDetail = { cat ->
                                                subScreen = AppSubScreen.Detail(DetailTarget.Category(cat.id))
                                            },
                                            onOpenAccountDetail = { acct ->
                                                subScreen = AppSubScreen.Detail(DetailTarget.Account(acct.id))
                                            },
                                            onAddIncomeCategory = { quickCreateCategoryType = TransactionType.INCOME },
                                            onAddAccount = { showQuickCreateAccount = true },
                                            onAddExpenseCategory = { quickCreateCategoryType = TransactionType.EXPENSE },
                                            onEditTransaction = { openReceipt(it) },
                                            onDeleteTransaction = { deleteWithUndo(it) },
                                            onOpenBudgets = { showBudgetManager = true },
                                            onOpenDebts = { focusedDebtId = null; subScreen = AppSubScreen.Debts },
                                            onClearSampleData = {
                                                viewModel.clearSampleData()
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Sample data cleared")
                                                }
                                            },
                                            onPuppyAnchorBounds = { key, rect -> puppyAnchorBounds[key] = rect },
                                            assistantLanguage = assistantLanguage
                                        )

                                        MainTab.ANALYTICS -> InsightsScreen(
                                            state = uiState,
                                            onSelectMonth = viewModel::selectMonth,
                                            onQuickAddClick = { openQuickAdd(TransactionType.EXPENSE) },
                                            onOpenSearchHistory = { subScreen = AppSubScreen.SearchHistory },
                                            onOpenBudgets = { showBudgetManager = true },
                                            onOpenCategoryDetail = { cat ->
                                                subScreen = AppSubScreen.Detail(DetailTarget.Category(cat.id))
                                            },
                                            onEditTransaction = { openReceipt(it) },
                                            onDeleteTransaction = { deleteWithUndo(it) }
                                        )

                                        MainTab.SETTINGS -> SettingsScreen(
                                            state = uiState,
                                            assistantLanguage = assistantLanguage,
                                            onOpenCompanionStudio = { showCompanionStudio = true },
                                            onOpenFinanceNews = ::openFinanceNews,
                                            puppyRoaming = puppyRoaming,
                                            onPuppyRoaming = { enabled ->
                                                puppyRoaming = enabled
                                                assistantPrefs.edit().putBoolean("puppy_roaming", enabled).apply()
                                            },
                                            puppyVoice = puppyVoice,
                                            onPuppyVoice = { enabled ->
                                                puppyVoice = enabled
                                                assistantPrefs.edit().putBoolean("puppy_voice", enabled).apply()
                                            },
                                            puppyInsights = puppyInsights,
                                            onPuppyInsights = { enabled ->
                                                puppyInsights = enabled
                                                assistantPrefs.edit().putBoolean("puppy_insights", enabled).apply()
                                            },
                                            onSelectAssistantLanguage = { language ->
                                                assistantLanguage = language
                                                assistantPrefs.edit().putString("language", language.name).apply()
                                            },
                                            onSelectCurrency = viewModel::setCurrencyCode,
                                            onSelectThemeMode = viewModel::setThemeMode,
                                            onSelectMonthStart = viewModel::setMonthStartDay,
                                            onOpenAccounts = { showAccountManager = true },
                                            onOpenCategories = { showCategoryManager = true },
                                            onOpenBudgets = { showBudgetManager = true },
                                            onExportCsv = {
                                                viewModel.generateCsv { csv ->
                                                    pendingCsvContent = csv
                                                    val fileName = "where-did-it-go-${DateUtils.formatIsoDate(DateUtils.todayEpochDay())}.csv"
                                                    csvCreateLauncher.launch(fileName)
                                                }
                                            },
                                            onClearSampleData = {
                                                viewModel.clearSampleData()
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Sample data cleared")
                                                }
                                            },
                                            onResetAllData = {
                                                viewModel.resetAllData()
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("All data reset")
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!useNavRail && subScreen != AppSubScreen.SearchHistory && subScreen != AppSubScreen.Debts) {
                    FloatingPillTabBar(
                        activeTab = activeTab,
                        language = assistantLanguage,
                        onSelectTab = { tab ->
                            activeTab = tab
                            focusedDebtId = null
                                        subScreen = AppSubScreen.None
                        },
                        floatingBg = financeColors.circleTileBg,
                        borderColor = financeColors.cardBorder,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
                if (!uiState.isLoading) {
                    val hasBottomNav = !useNavRail && subScreen != AppSubScreen.SearchHistory && subScreen != AppSubScreen.Debts
                    RoamingPuppy(
                        config = companionConfig,
                        mood = companionMood,
                        travelTargetInRoot = companionTravelTarget,
                        onTravelComplete = { companionTravelTarget = null },
                        roaming = puppyRoaming,
                        bottomNavigation = hasBottomNav,
                        paused = puppyListening || showAssistant || showQuickAddSheet || showCategoryManager || showAccountManager || showBudgetManager,
                        message = puppyMessage,
                        onDismissMessage = { puppyMessage = null },
                        onReport = {
                            uiState.monthlyTrend.lastOrNull()?.let { viewModel.selectMonth(it.monthStartEpochDay) }
                            activeTab = MainTab.ANALYTICS
                            subScreen = AppSubScreen.None
                            puppyMessage = null
                            puppySpeaker.stop()
                        },
                        onNews = ::openFinanceNews,
                        onQuickAction = { action ->
                            puppyMessage = null; puppySpeaker.stop()
                            assistantInput = "$action "; assistantHint = ""; showAssistant = true
                        },
                        onTextInput = {
                            if (puppyListening) {
                                inlineVoiceRecognizer.stop()
                                puppyListening = false
                            }
                            if (inlineVoiceCorrection != null) editVoiceCorrection()
                            else { assistantInput = ""; assistantHint = ""; showAssistant = true }
                        },
                        onShowMessage = {},
                        onOpenVoice = ::toggleInlineListening,
                        listening = puppyListening,
                        voiceStatus = inlineVoiceStatus,
                        language = assistantLanguage
                    )
                }
            }
        }
    }

    pendingAccountRemoval?.let { account ->
        val fallback = uiState.accounts.firstOrNull { it.account.id != account.id }?.account
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingAccountRemoval = null },
            title = { Text("Remove ${account.name}?") },
            text = { Text(if (fallback == null) "Keep at least one account."
                else "History and debts linked to this account will be moved to ${fallback.name}. The account's starting balance will be removed.") },
            confirmButton = {
                androidx.compose.material3.TextButton(enabled = fallback != null, onClick = {
                    pendingAccountRemoval = null
                    viewModel.deleteAccount(account) { removed ->
                        scope.launch { snackbarHostState.showSnackbar(if (removed) "${account.name} removed" else "Could not remove account") }
                    }
                }) { Text("Remove account") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { pendingAccountRemoval = null }) { Text("Cancel") } }
        )
    }
    if (showCompanionStudio) {
        CompanionStudio(initial = companionConfig, language = assistantLanguage, voices = puppySpeaker.voices,
            onPreviewVoice = { draft -> puppySpeaker.speak("Hello, I am your companion.", assistantLanguage, draft, preview = true) },
            onApply = { draft -> companionConfig = draft; draft.save(assistantPrefs); puppySpeaker.stop(); showCompanionStudio = false },
            onDismiss = { puppySpeaker.stop(); showCompanionStudio = false })
    }
    if (showFinanceNews) {
        FinancialNewsSheet(headlines = newsItems, loading = newsLoading, onDismiss = { showFinanceNews = false }, onRefresh = {
            scope.launch {
                newsLoading = true
                try { newsItems = FinancialNews.refresh(assistantPrefs, force = true) } finally { newsLoading = false }
            }
        })
    }
    if (showAssistant && !uiState.isLoading) {
        com.example.ui.screens.AssistantSheet(
            initialInput = assistantInput, hint = assistantHint, companion = companionConfig,
            shortcuts = shortcuts,
            onSaveShortcut = { phrase, command ->
                val key = AssistantCommands.shortcutKey(phrase)
                if (key.isNotBlank() && command.isNotBlank() && key != AssistantCommands.shortcutKey(command)) {
                    shortcuts = shortcuts + (key to command.trim())
                    com.example.util.AssistantShortcuts.save(assistantPrefs, shortcuts)
                    true
                } else false
            },
            onDeleteShortcut = { key ->
                shortcuts = shortcuts - key
                com.example.util.AssistantShortcuts.save(assistantPrefs, shortcuts)
            },
            onDismiss = { showAssistant = false }, onCommand = ::runAssistant
        )
    }
    receiptTransactionId?.let { id ->
        val item = uiState.allTransactions.firstOrNull { it.transaction.id == id }
        if (item != null) {
            com.example.ui.screens.TransactionReceiptSheet(
                item = item,
                currency = uiState.preferences.currencyCode,
                onDismiss = { receiptTransactionId = null },
                onEdit = {
                    receiptTransactionId = null
                    openQuickAdd(editing = item.transaction)
                },
                onDelete = {
                    receiptTransactionId = null
                    deleteWithUndo(item.transaction)
                }
            )
        }
    }
    if (showQuickAddSheet) {
        QuickAddSheet(
            editingTransaction = editingTransaction,
            initialType = quickAddInitialType,
            initialCategoryId = quickAddInitialCategoryId,
            initialAccountId = quickAddInitialAccountId,
            initialToAccountId = quickAddInitialToAccountId,
            accounts = uiState.accounts,
            expenseCategories = uiState.expenseCategories,
            incomeCategories = uiState.incomeCategories,
            currencyCode = uiState.preferences.currencyCode,
            onDismiss = { showQuickAddSheet = false },
            onSave = { existing, amount, type, categoryId, accountId, toAccountId, note, date, subcategory ->
                viewModel.saveTransaction(existing, amount, type, categoryId, accountId, toAccountId, note, date, subcategory = subcategory)
                scope.launch {
                    snackbarHostState.showSnackbar(if (existing != null) "Transaction updated" else if (type == TransactionType.EXPENSE) "Expense recorded" else "Transaction recorded")
                }
            },
            onDelete = { deleteWithUndo(it) },
            onOpenCategoryManager = { showCategoryManager = true }
        )
    }

    if (showCategoryManager) {
        CategoryManagerSheet(
            categories = uiState.categories,
            onDismiss = { showCategoryManager = false },
            onSaveCategory = viewModel::saveCategory,
            onDeleteCategory = { cat ->
                viewModel.deleteCategory(cat) { deleted ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (deleted) "${cat.name} deleted" else "Keep at least one category"
                        )
                    }
                }
            }
        )
    }

    if (showAccountManager) {
        AccountManagerSheet(
            accounts = uiState.accounts,
            currencyCode = uiState.preferences.currencyCode,
            onDismiss = { showAccountManager = false },
            onSaveAccount = viewModel::saveAccount,
            onDeleteAccount = { acct ->
                viewModel.deleteAccount(acct) { deleted ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (deleted) "${acct.name} deleted" else "Keep at least one account"
                        )
                    }
                }
            }
        )
    }

    if (showBudgetManager) {
        BudgetManagerSheet(
            overallBudget = uiState.preferences.overallMonthlyBudget,
            categoryBudgets = uiState.categoryBudgets,
            currencyCode = uiState.preferences.currencyCode,
            onDismiss = { showBudgetManager = false },
            onSaveOverallBudget = { amt ->
                viewModel.updateOverallBudget(amt)
                scope.launch {
                    snackbarHostState.showSnackbar("Overall budget updated")
                }
            },
            onSaveCategoryBudget = viewModel::updateCategoryBudget
        )
    }

    quickCreateCategoryType?.let { targetType ->
        CategoryEditDialog(
            existing = null,
            defaultType = targetType,
            onDismiss = { quickCreateCategoryType = null },
            onSave = { name, iconKey, colorHex, type, budget ->
                viewModel.saveCategory(null, name, iconKey, colorHex, type, budget)
                quickCreateCategoryType = null
            }
        )
    }

    editingCategoryDirectly?.let { cat ->
        CategoryEditDialog(
            existing = cat,
            defaultType = cat.type,
            onDismiss = { editingCategoryDirectly = null },
            onSave = { name, iconKey, colorHex, type, budget ->
                viewModel.saveCategory(cat, name, iconKey, colorHex, type, budget)
                editingCategoryDirectly = null
            }
        )
    }

    if (showQuickCreateAccount) {
        AccountEditDialog(
            existing = null,
            currencyCode = uiState.preferences.currencyCode,
            onDismiss = { showQuickCreateAccount = false },
            onSave = { name, iconKey, colorHex, balance ->
                viewModel.saveAccount(null, name, iconKey, colorHex, balance)
                showQuickCreateAccount = false
            }
        )
    }

    editingAccountDirectly?.let { acct ->
        AccountEditDialog(
            existing = acct,
            currencyCode = uiState.preferences.currencyCode,
            onDismiss = { editingAccountDirectly = null },
            onSave = { name, iconKey, colorHex, balance ->
                viewModel.saveAccount(acct, name, iconKey, colorHex, balance)
                editingAccountDirectly = null
            },
            onDelete = if (uiState.accounts.size > 1) {
                { target ->
                    viewModel.deleteAccount(target) { deleted ->
                        if (deleted) subScreen = AppSubScreen.None
                    }
                }
            } else null
        )
    }
    }
}

@Composable
private fun FloatingPillTabBar(
    activeTab: MainTab,
    language: AssistantLanguage,
    onSelectTab: (MainTab) -> Unit,
    floatingBg: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = floatingBg.copy(alpha = 0.96f),
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val capsuleColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(durationMillis = 180),
                    label = "nav_capsule_bg"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(durationMillis = 180),
                    label = "nav_icon_tint"
                )
                val labelTint by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(durationMillis = 180),
                    label = "nav_label_tint"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(capsuleColor)
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 6.dp, vertical = 7.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = FinanceUiText.label(tab.label, language),
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = FinanceUiText.label(tab.label, language),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = labelTint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
