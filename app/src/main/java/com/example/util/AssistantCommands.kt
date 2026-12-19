package com.example.util

import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtEntity
import com.example.data.local.DebtDirection
import com.example.data.local.TransactionType
import com.example.data.local.TransactionEntity
import java.text.Normalizer
import java.util.Locale

sealed class AssistantCommand {
    data class Transfer(val amount: Double, val from: AccountEntity, val to: AccountEntity, val categoryId: Long) : AssistantCommand()
    data class Expense(val entry: ParsedVoiceTransaction) : AssistantCommand()
    data class AddCategory(val amount: Double, val category: CategoryEntity, val account: AccountEntity) : AssistantCommand()
    data class AdjustAccount(val amount: Double, val account: AccountEntity, val category: CategoryEntity, val increase: Boolean) : AssistantCommand()
    data class RemoveAccount(val account: AccountEntity) : AssistantCommand()
    data class ReassignTransaction(val transaction: TransactionEntity, val account: AccountEntity) : AssistantCommand()
    data class ReduceTransaction(val transaction: TransactionEntity, val amount: Double) : AssistantCommand()
    data class RemoveDebt(val debt: DebtEntity) : AssistantCommand()
    data class RemoveTransaction(val transaction: TransactionEntity) : AssistantCommand()
    data class Repay(val debt: DebtEntity, val amount: Double, val account: AccountEntity) : AssistantCommand()
    data class AddDebt(val person: String, val direction: String, val amount: Double, val account: AccountEntity,
                       val moveMoney: Boolean) : AssistantCommand()
    data class Balance(val account: AccountEntity?) : AssistantCommand()
    object Debts : AssistantCommand()
    object Analytics : AssistantCommand()
    object History : AssistantCommand()
    object Settings : AssistantCommand()
    object Transactions : AssistantCommand()
    object FinanceNews : AssistantCommand()
    object CompanionStudio : AssistantCommand()
    object VoiceInput : AssistantCommand()
    object QuickAdd : AssistantCommand()
    object AccountManager : AssistantCommand()
    object CategoryManager : AssistantCommand()
    object BudgetManager : AssistantCommand()
    object Help : AssistantCommand()
    data class Clarify(val message: String) : AssistantCommand()
}

object AssistantCommands {
    private fun normalize(s: String): String = Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
        .replace('ى', 'ي').replace('ة', 'ه').replace("ـ", "")
        .map { when (it) { in '٠'..'٩' -> ('0'.code + it.code - '٠'.code).toChar()
            in '۰'..'۹' -> ('0'.code + it.code - '۰'.code).toChar(); else -> it } }.joinToString("")

    private fun has(s: String, phrase: String): Boolean = Regex(
        "(?<![\\p{L}\\p{N}])" + Regex.escape(normalize(phrase)) + "(?![\\p{L}\\p{N}])"
    ).containsMatchIn(s)

    fun shortcutKey(raw: String): String = normalize(raw).trim().trimEnd('.', '!', '?', '،', '؟')
        .replace(Regex("\\s+"), " ")

    fun isNavigationCommand(raw: String): Boolean {
        val s = normalize(raw)
        return listOf("settings", "parametres", "ajustes", "configuracion", "configuracoes", "einstellungen", "ayarlar", "设置", "設定", "설정", "настройки",
            "analytics", "analysis", "analytique", "analisis", "analise", "分析", "аналитика", "التحليلات",
            "transactions page", "show transactions", "dashboard", "home screen", "accueil", "transacciones", "交易", "取引", "거래", "операции",
            "transaction history", "show history", "open history", "historique", "historial", "verlauf", "历史", "履歴", "기록", "история", "السجل",
            "show debts", "open debts", "debt screen", "financial news", "market news", "actualites financieres", "noticias financieras", "财经新闻", "金融ニュース",
            "companion studio", "customize companion", "voice input", "voice entry", "open voice input", "quick add", "open add form", "new transaction",
            "open accounts", "show accounts", "manage accounts", "accounts page", "open categories", "show categories", "manage categories", "category manager",
            "open budgets", "show budgets", "manage budgets", "budget manager", "monthly budgets", "help", "teach me", "show commands", "what can you do")
            .any { has(s, it) }
    }

    fun isDirectCommand(raw: String): Boolean {
        val s = normalize(raw.trim())
        return listOf("add", "record", "log", "remove", "delete", "erase", "extract", "subtract", "withdraw", "take away", "change", "swap", "move", "transfer", "move money", "repay",
            "settle", "pay back", "balance", "analytics", "show debts", "ajoute", "supprime", "supprimer",
            "vire", "rembourse", "solde", "سجل", "زيد", "حيد", "احذف", "مسح", "حول", "سدد", "الرصيد", "التحليلات")
            .any { has(s, it) }
    }

    fun parse(raw: String, accounts: List<AccountEntity>, expenses: List<CategoryEntity>,
              incomes: List<CategoryEntity>, debts: List<Pair<DebtEntity, Double>>, focusedDebtId: Long? = null,
              transactions: List<TransactionEntity> = emptyList()): AssistantCommand {
        val s = normalize(raw.trim())
        fun any(vararg words: String) = words.any { has(s, it) }
        if (any("not", "never", "don't", "dont", "ne pas", "لا", "مت"))
            return AssistantCommand.Clarify("I won't change anything. Please state the action you want without a negative instruction.")
        if (any("settings", "open settings", "parametres", "الاعدادات", "ajustes", "configuracion", "configuracoes",
                "einstellungen", "impostazioni", "ayarlar", "设置", "設定", "설정", "настройки", "instellingen", "सेटिंग्स"))
            return AssistantCommand.Settings
        if (any("analytics", "analysis", "open analytics", "analytique", "analisis", "analise", "analysen", "analisi",
                "istatistikler", "统计", "分析", "분석", "аналитика", "analitika", "التحليلات"))
            return AssistantCommand.Analytics
        if (any("open transactions", "show transactions", "transactions page", "dashboard", "home screen", "accueil",
                "transacciones", "transacoes", "transaktionen", "transazioni", "işlemler", "islemler", "交易", "取引",
                "거래", "операции", "transacties", "المعاملات", "الحركات")) return AssistantCommand.Transactions
        if (any("transaction history", "show history", "open history", "history page", "historique", "historial",
                "histórico", "verlauf", "cronologia", "gecmis", "历史", "履歴", "기록", "история", "geschiedenis", "السجل"))
            return AssistantCommand.History
        if (any("show debts", "open debts", "debt screen", "debt history", "debt and owed", "mes dettes", "ديون", "الديون"))
            return AssistantCommand.Debts
        if (any("open finance news", "show finance news", "financial news", "market news", "news", "actualites financieres",
                "noticias financieras", "finanznachrichten", "notizie finanziarie", "finansnyheter", "finans haberleri",
                "财经新闻", "金融ニュース", "금융 뉴스", "финансовые новости", "أخبار مالية"))
            return AssistantCommand.FinanceNews
        if (any("companion studio", "open companion studio", "customize companion", "change companion", "studio compagnon",
                "personalizar companero", "begleiter studio", "studio compagno", "companions aanpassen"))
            return AssistantCommand.CompanionStudio
        if (any("open voice input", "voice input", "voice entry", "start voice entry", "dictate transaction",
                "saisie vocale", "entrada por voz", "spracheingabe", "inserimento vocale", "sesli giris",
                "语音输入", "音声入力", "음성 입력", "голосовой ввод", "الادخال الصوتي"))
            return AssistantCommand.VoiceInput
        if (any("quick add", "open quick add", "open add form", "new transaction", "new expense form", "new income form",
                "ajout rapide", "nuevo movimiento", "neue transaktion", "nuova transazione", "hizli ekle",
                "快速添加", "新しい取引", "새 거래", "новая операция", "إضافة سريعة")) return AssistantCommand.QuickAdd
        if (any("open accounts", "show accounts", "manage accounts", "accounts page", "comptes", "cuentas", "konten",
                "conti", "hesaplar", "账户", "口座", "계좌", "счета", "rekeningen", "الحسابات"))
            return AssistantCommand.AccountManager
        if (any("open categories", "show categories", "manage categories", "category manager", "categories page", "categories",
                "catégories", "categorias", "kategorien", "categorie", "kategoriler", "分类", "カテゴリ", "카테고리",
                "категории", "categorieen", "الفئات", "التصنيفات")) return AssistantCommand.CategoryManager
        if (any("open budgets", "show budgets", "manage budgets", "budget manager", "monthly budgets", "budgets",
                "budgets mensuels", "presupuestos", "budgets monatlich", "budget mensili", "aylik butceler",
                "预算", "予算", "예산", "бюджеты", "maandbudgetten", "الميزانيات"))
            return AssistantCommand.BudgetManager
        if (any("help", "teach me", "show commands", "what can you do", "command examples", "learn commands",
                "aide", "ayuda", "hilfe", "aiuto", "yardim", "帮助", "ヘルプ", "도움말", "помощь", "مساعدة"))
            return AssistantCommand.Help
        fun accountsIn(part: String): List<AccountEntity> {
            val aliases = mapOf(
                "cash" to listOf("cash", "cash wallet", "wallet", "liquide", "especes", "كاش", "الكاش", "بالكاش", "نقدا"),
                "bank" to listOf("bank", "bank card", "carte bancaire", "carte", "بنك", "البنك", "كارط", "كارت"),
                "savings" to listOf("savings", "epargne", "ادخار")
            )
            val matches = accounts.filter { account ->
                has(part, account.name) || aliases[account.iconKey].orEmpty().any { has(part, it) }
            }
            val distinct = matches.filter { candidate -> matches.none { other ->
                other.id != candidate.id && other.name.length > candidate.name.length && has(normalize(other.name), candidate.name)
            } }
            return distinct
        }
        fun accountIn(part: String): AccountEntity? = accountsIn(part).singleOrNull()
        val numbers = Regex("(?<![\\p{L}\\p{N}])\\d+(?:[.,]\\d{1,2})?(?![\\p{L}\\p{N}])")
            .findAll(s).mapNotNull { it.value.replace(',', '.').toDoubleOrNull() }.toList()
        val commandAmount = VoiceTransactionParser.commandAmount(raw)
        val amount = commandAmount
        val debtMatches = debts.filter { has(s, it.first.person) }
        val refersToCurrent = any("this debt", "this record", "cette dette", "هاد الدين", "هذا الدين")
        val debt = if (debtMatches.isEmpty() && refersToCurrent) debts.singleOrNull { it.first.id == focusedDebtId }
            else debtMatches.singleOrNull()
        val addIntent = any("add", "record", "log", "ajoute", "ajouter", "agrega", "agregar", "anade", "adicionar",
            "hinzufugen", "hinzufuegen", "aggiungi", "aggiungere", "toevoegen", "ekle", "добавить", "добавь",
            "添加", "追加", "추가", "जोड़ें", "جودي", "سجل", "زيد")
        val removeIntent = any("delete", "remove", "erase", "extract", "subtract", "withdraw", "take away", "supprime", "supprimer",
            "eliminar", "borrar", "quitar", "entfernen", "loschen", "rimuovi", "elimina", "sil", "удалить", "删除", "削除", "삭제",
            "हटाएं", "حيد", "مسح", "احذف")
        val parsedVoiceEntry = if (commandAmount != null && (addIntent || removeIntent))
            VoiceTransactionParser.parse(raw, accounts, expenses, incomes)?.takeIf { it.categoryRecognized }
        else null
        val categoryMatches = (incomes + expenses).filter { category ->
            has(s, category.name) || (category.iconKey == "salary" &&
                listOf("salary", "sallary", "sallery", "salaire", "راتب", "الراتب", "صالير", "salair", "خلصه")
                    .any { has(s, it) }) || category.id == parsedVoiceEntry?.categoryId
        }
        val specificCategories = categoryMatches.filter { candidate -> categoryMatches.none { other ->
            other.id != candidate.id && other.name.length > candidate.name.length && has(normalize(other.name), candidate.name)
        } }
        val category = specificCategories.singleOrNull()
        if (removeIntent && amount == null && any("account", "wallet", "cash wallet", "bank card", "cash", "compte", "حساب") &&
            !any("debt", "dette", "transaction", "expense", "income", "last", "latest")) {
            return accountIn(s)?.let { AssistantCommand.RemoveAccount(it) }
                ?: AssistantCommand.Clarify("Name one account to remove.")
        }
        if (amount == null && any("move", "change", "reassign", "switch") && any("last", "latest", "transaction")) {
            val named = accountsIn(s)
            val target = Regex("""(?:\bto\b|\bvers\b|الى)\s+(.+)""").find(s)?.groupValues?.get(1)?.let(::accountIn)
            val source = Regex("""(?:\bfrom\b|\bde\b|من)\s+(.+?)(?:\s+to\s+|\s+vers\s+|$)""")
                .find(s)?.groupValues?.get(1)?.let(::accountIn)
            if (target == null || named.size < 2 || source == null || source.id == target.id)
                return AssistantCommand.Clarify("Name the source and destination accounts.")
            val tx = transactions.filter { it.id > 0 && it.accountId == source.id &&
                it.type in setOf(TransactionType.INCOME, TransactionType.EXPENSE) &&
                (category == null || it.categoryId == category.id) }
                .maxWithOrNull(compareBy<TransactionEntity> { it.dateEpochDay }.thenBy { it.createdAtMillis }.thenBy { it.id })
            return tx?.let { AssistantCommand.ReassignTransaction(it, target) }
                ?: AssistantCommand.Clarify("No matching transaction was found.")
        }
        if ((addIntent || removeIntent) && amount != null && categoryMatches.isEmpty() &&
            !any("transfer", "move money", "debt", "dette", "دين", "الدين")) {
            val account = accountIn(s)
            if (account != null) {
                val choices = if (addIntent) incomes else expenses
                val adjustmentCategory = choices.firstOrNull { it.name.startsWith("Other", ignoreCase = true) }
                return if (adjustmentCategory != null) AssistantCommand.AdjustAccount(amount, account, adjustmentCategory, addIntent)
                    else AssistantCommand.Clarify("Create an Other category first, or name a transaction category.")
            }
        }
        if ((addIntent || removeIntent) && categoryMatches.isNotEmpty() && commandAmount != null &&
            !any("debt", "dette", "دين", "الدين")) {
            if (category == null) return AssistantCommand.Clarify("Which category should I use?")
            if (accountsIn(s).size > 1) return AssistantCommand.Clarify("Choose one account for this command.")
            val explicitAccount = accountIn(s)
            if (addIntent) {
                if (explicitAccount == null && any("from", "to account", "into", "avec", "من"))
                    return AssistantCommand.Clarify("Name the account to use for this transaction.")
                val recentAccount = transactions.firstOrNull { it.id > 0 && it.categoryId == category.id }
                    ?.accountId?.let { id -> accounts.firstOrNull { it.id == id } }
                val account = explicitAccount ?: recentAccount ?: accounts.firstOrNull()
                    ?: return AssistantCommand.Clarify("Add an account first.")
                if (parsedVoiceEntry != null) {
                    val afterFor = Regex("(?i)\\bfor\\s+(.+?)(?=\\s+(?:from|with|using|paid|today|yesterday)\\b|$)")
                        .find(raw)?.groupValues?.get(1)?.trim()?.take(100)
                    return AssistantCommand.Expense(parsedVoiceEntry.copy(
                        note = afterFor?.takeIf { it.isNotBlank() } ?: parsedVoiceEntry.note,
                        accountId = account.id
                    ))
                }
                return AssistantCommand.AddCategory(commandAmount, category, account)
            }
            val matching = transactions.filter { it.id > 0 && it.categoryId == category.id &&
                it.type == category.type && (explicitAccount == null || it.accountId == explicitAccount.id) }
                .sortedWith(compareByDescending<TransactionEntity> { it.dateEpochDay }.thenByDescending { it.createdAtMillis }
                    .thenByDescending { it.id })
            val latest = matching.firstOrNull() ?: return AssistantCommand.Clarify("No matching transaction to reduce.")
            if (commandAmount > latest.amount + .000001)
                return AssistantCommand.Clarify("The latest ${category.name} transaction is smaller than that amount. Choose a transaction in history.")
            return AssistantCommand.ReduceTransaction(latest, commandAmount)
        }
        if (removeIntent && any("last", "latest", "dernier", "اخر") && !any("debt", "dette", "دين", "الدين")) {
            if ((categoryMatches.isNotEmpty() && category == null) ||
                (category == null && !any("transaction", "expense", "income", "entry")))
                return AssistantCommand.Clarify("Name the category or say which transaction type to remove.")
            val latest = transactions.filter { it.id > 0 && it.type in setOf(TransactionType.INCOME, TransactionType.EXPENSE) &&
                (category == null || it.categoryId == category.id) &&
                (!any("expense") || it.type == TransactionType.EXPENSE) && (!any("income") || it.type == TransactionType.INCOME) }
                .maxWithOrNull(compareBy<TransactionEntity> { it.dateEpochDay }.thenBy { it.createdAtMillis }.thenBy { it.id })
            return latest?.let { AssistantCommand.RemoveTransaction(it) }
                ?: AssistantCommand.Clarify("No matching transaction was found.")
        }
        if (removeIntent) {
            if (any("debt", "dette", "دين", "الدين")) return if (debt != null) AssistantCommand.RemoveDebt(debt.first)
                else AssistantCommand.Clarify("Name one debt to remove.")
            val matches = transactions.filter { it.id > 0 && it.note.isNotBlank() && has(s, it.note.trim()) }
            return if (matches.size == 1) AssistantCommand.RemoveTransaction(matches.single())
            else AssistantCommand.Clarify("Name one transaction exactly, or use transaction history to choose it.")
        }
        val oweMatch = Regex("""(?i)^\s*i owe\s+(.+?)\s+(?:\d|one\b|two\b|three\b|four\b|five\b|six\b|seven\b|eight\b|nine\b|ten\b|twenty\b|thirty\b|forty\b|fifty\b)""").find(raw)
        val owedMatch = Regex("""(?i)^\s*(.+?)\s+owes me\s+""").find(raw)
        val lentMatch = Regex("""(?i)^\s*i lent\s+.+?\s+to\s+(.+?)(?:\s+from\s+.+)?[.!?]?\s*$""").find(raw)
        if (oweMatch != null || owedMatch != null || lentMatch != null) {
            val person = (oweMatch?.groupValues?.get(1) ?: owedMatch?.groupValues?.get(1) ?: lentMatch?.groupValues?.get(1))
                ?.trim()?.trimEnd('.', '!', '?')?.take(80).orEmpty()
            if (amount == null || person.isBlank()) return AssistantCommand.Clarify("Include the person's name and amount.")
            val account = accountIn(s) ?: if (any("from", "into")) null else accounts.firstOrNull()
            if (account == null) return AssistantCommand.Clarify("Name the account for this debt.")
            return AssistantCommand.AddDebt(person, if (oweMatch != null) DebtDirection.BORROWED else DebtDirection.LENT,
                amount, account, moveMoney = lentMatch != null)
        }
        if (any("transfer", "move money", "vire", "virer", "transfere", "transfert", "حول", "حول ليا", "تحويل") ||
            (amount != null && any("change", "move", "swap") && any("from", "de", "من") && any("to", "vers", "الى", "الي", "ل"))) {
            val match = Regex("(?<![\\p{L}\\p{N}])(?:from|de|من)\\s+(.+?)\\s+(?:to|vers|الى|الي|ل)\\s+(.+)").find(s)
            val reverse = Regex("""\bto\s+(.+?)\s+from\s+(.+)""").find(s)
            val from = match?.groupValues?.get(1)?.let(::accountIn) ?: reverse?.groupValues?.get(2)?.let(::accountIn)
            val to = match?.groupValues?.get(2)?.let(::accountIn) ?: reverse?.groupValues?.get(1)?.let(::accountIn)
            return if (amount != null && from != null && to != null && from.id != to.id && expenses.isNotEmpty())
                AssistantCommand.Transfer(amount, from, to, expenses.first().id)
            else AssistantCommand.Clarify("Specify one amount and two different accounts, for example: transfer 50 from Cash to Bank Card.")
        }
        if (any("repay", "pay debt", "pay back", "settle", "rembourser", "rembourse", "خلص الدين", "سدد", "رد الدين")) {
            val account = accountIn(s)
            val value = amount ?: if (numbers.isEmpty() && any("settle")) debt?.second else null
            return if (debt != null && account != null && value != null && value > 0 && value <= debt.second + 0.000001)
                AssistantCommand.Repay(debt.first, value, account)
            else AssistantCommand.Clarify("Specify the debt name, repayment amount and account. The amount cannot exceed the outstanding debt.")
        }
        if (any("balance", "solde", "الرصيد", "رصيد")) {
            val account = accountIn(s)
            if (account == null && any("balance of", "solde de", "رصيد حساب"))
                return AssistantCommand.Clarify("Which account balance do you mean?")
            return AssistantCommand.Balance(account)
        }
        if (any("ate", "eat", "bought", "buy", "purchase", "paid for", "spent on", "received", "earned", "mange", "achete", "gaste", "compre", "pague", "gasté", "recibi", "gané", "ausgegeben", "gekauft", "erhalten", "speso", "comprato", "ricevuto", "harcadim", "aldim", "aldim", "harcadım", "harcadı", "花了", "買った", "使いました", "썼어요", "샀어요", "потратил", "купил", "जोड़ें", "खर्च", "получил", "توصلت", "كليت", "اكلت", "شريت", "خديت", "طلبت", "add expense", "record expense", "log expense", "add", "record", "log", "ajoute", "agregar", "adicionar", "hinzufugen", "hinzufuegen", "aggiungi", "toevoegen", "ekle", "добавить", "добавь", "添加", "追加", "추가", "سجل", "زيد")) {
            if (any("debt", "dette", "دين", "الدين"))
                return AssistantCommand.Clarify("Use Debt & owed to add a new debt.")
            val entry = VoiceTransactionParser.parse(raw, accounts, expenses, incomes)
            if (entry != null && entry.type in setOf(TransactionType.EXPENSE, TransactionType.INCOME) &&
                entry.amount.isFinite() && entry.amount > 0 &&
                (entry.categoryRecognized || entry.type == TransactionType.INCOME) && commandAmount != null) {
                val accountId = entry.accountId ?: transactions.firstOrNull { it.id > 0 && it.categoryId == entry.categoryId }
                    ?.accountId?.takeIf { id -> accounts.any { it.id == id } } ?: accounts.firstOrNull()?.id
                    ?: return AssistantCommand.Clarify("Add an account first.")
                val adding = any("add", "record", "log", "ajoute", "سجل", "زيد")
                val afterFor = Regex("(?i)\\bfor\\s+(.+?)(?=\\s+(?:from|with|using|paid|today|yesterday)\\b|$)")
                    .find(raw)?.groupValues?.get(1)?.trim()?.take(100)
                val note = if (adding && !afterFor.isNullOrBlank()) afterFor else entry.note
                return AssistantCommand.Expense(entry.copy(note = note, accountId = accountId))
            }
            return AssistantCommand.Clarify("Include one amount, a recognizable category and an account, for example: I ate tagine for 20 from Cash.")
        }
        return AssistantCommand.Clarify("Try a transfer, expense, debt removal, repayment, balance or analytics request.")
    }
}
