package com.example.util

import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionType
import java.text.Normalizer
import java.util.Locale

data class ParsedVoiceTransaction(
    val type: String,
    val amount: Double,
    val fromLabel: String,
    val fromIconKey: String,
    val fromColorHex: Long,
    val toLabel: String,
    val toIconKey: String,
    val toColorHex: Long,
    val categoryId: Long,
    val accountId: Long?,
    val toAccountId: Long?,
    val note: String,
    val categoryRecognized: Boolean = false,
    val dateEpochDay: Long = DateUtils.todayEpochDay(),
    val timeMinutes: Int? = DateUtils.currentTimeMinutes()
)

object VoiceTransactionParser {
    private fun normalize(value: String): String = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه')
        .replace('ـ'.toString(), "")
        .map { if (it in '٠'..'٩') ('0'.code + it.code - '٠'.code).toChar()
            else if (it in '۰'..'۹') ('0'.code + it.code - '۰'.code).toChar() else it }.joinToString("")

    fun spokenAction(transcript: String): String? {
        val phrase = normalize(transcript).trim().trimEnd('.', '!', '?', '،', '؟').replace(Regex("\\s+"), " ")
        val action = when (phrase) {
            "ad", "ad only", "add only" -> "add"
            "add", "record", "log", "ajoute", "ajouter", "agrega", "agregar", "anade", "adicionar", "hinzufugen", "hinzufuegen",
            "aggiungi", "aggiungere", "toevoegen", "ekle", "добавить", "добавь", "添加", "追加", "추가", "जोड़ें", "سجل", "زيد" -> "add"
            "remove", "delete", "erase", "supprime", "supprimer", "eliminar", "borrar", "quitar", "entfernen", "loschen",
            "rimuovi", "elimina", "sil", "удалить", "删除", "削除", "삭제", "हटाएं", "حيد", "مسح", "احذف" -> "remove"
            "transfer", "vire", "virer", "transfere", "transfert", "transferir", "transfiere", "uberweisen", "überweisen",
            "trasferisci", "aktar", "перевести", "转账", "振込", "이체", "حول", "تحويل" -> "transfer"
            "change", "swap", "cambia", "cambiar", "cambiar", "ander", "aendern", "modifica", "degistir", "変更", "변경", "изменить" -> "change"
            "extract", "subtract", "withdraw", "take away", "retirer", "retira", "abheben", "preleva", "çek", "снять", "取出", "引き出す", "인출" -> "extract"
            else -> phrase
        }
        return action.takeIf { it in setOf("add", "remove", "transfer", "change", "extract", "subtract") }
    }

    fun correctSpokenAdd(transcript: String): String {
        val alias = Regex("(?i)^\\s*ad(?:\\s+only)?(?=\\s|$)").find(transcript) ?: return transcript
        val remainder = transcript.substring(alias.range.last + 1).trimStart()
        return if (remainder.isEmpty()) "add" else "add $remainder"
    }

    private fun containsPhrase(text: String, phrase: String): Boolean =
        Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(normalize(phrase)) + "(?![\\p{L}\\p{N}])")
            .containsMatchIn(text)

    private val numberWords = buildMap<String, Double> {
        fun add(values: List<String>) { values.forEachIndexed { i, words -> words.split("|").forEach { put(normalize(it), i.toDouble()) } } }
        add(listOf("zero|zéro|صفر", "one|un|une|واحد|واحده|wahed|wahd", "two|deux|جوج|زوج|اثنان|ثانيان|jouj|jوج",
            "three|trois|ثلاثه|تلاته|ثلاث|tlata|tlatha", "four|quatre|اربعه|ربعه|rbe3a",
            "five|cinq|خمسه|خمس|khmsa", "six|سته|ست|stta", "seven|sept|سبعه|سبع|sb3a",
            "eight|huit|ثمانيه|تمانيه|تمان|tmnya", "nine|neuf|تسعه|تسع|ts3a",
            "ten|dix|عشره|عشر|3chra", "eleven|onze|احد عشر", "twelve|douze",
            "thirteen|treize", "fourteen|quatorze", "fifteen|quinze", "sixteen|seize",
            "seventeen|dix sept", "eighteen|dix huit", "nineteen|dix neuf"))
        val tens = mapOf(20 to "twenty|vingt|عشرين|عشرون|3شرين|3chrin|3chrine",
            30 to "thirty|trente|ثلاثين|تلاتين|tlattin", 40 to "forty|quarante|اربعين|ربعين|rb3in",
            50 to "fifty|cinquante|خمسين|khmsin", 60 to "sixty|soixante|ستين|sttin",
            70 to "seventy|سبعين|sb3in", 80 to "eighty|quatre vingt|quatre vingts|تمانين",
            90 to "ninety|تسعين|ts3in")
        tens.forEach { (n, aliases) -> aliases.split("|").forEach { put(normalize(it), n.toDouble()) } }
    }
    private val scales = mapOf("hundred" to 100.0, "cent" to 100.0, "cents" to 100.0,
        "ميه" to 100.0, "مئه" to 100.0, "مية" to 100.0, "mya" to 100.0,
        "thousand" to 1000.0, "mille" to 1000.0, "الف" to 1000.0, "alf" to 1000.0,
        "million" to 1000000.0, "مليون" to 1000000.0)
    private val currency = """(?:mad|dhs?|dirhams?|درهم|دراهم|دراهمي|dh|euros?|eur|usd|dollars?)"""
    private val numberAccount = Regex("""(?<![\p{L}])(?:bank\s+)?(?:account|compte|حساب|الحساب)\s*(?:number|no\.?|#|رقم)?\s*(one|two|three|four|un|deux|trois|واحد|جوج|ثلاثه|[0-9]+)(?![\p{L}\p{N}])""")
    private val timePattern = Regex("""\b(\d{1,2}):(\d{2})\s*([ap]m)?\b|\b(\d{1,2})\s*([ap]m)\b""")

    private fun amount(text: String): Double? {
        val numeric = Regex("""(?<![\p{L}\p{N}])(\d+(?:[ ,]\d{3})*(?:[.,]\d{1,2})?)(?![\p{L}\p{N}])""")
            .findAll(text).toList()
        val nearCurrency = numeric.firstOrNull {
            Regex("""^\s*""" + currency + """(?![\p{L}])""").containsMatchIn(text.substring(it.range.last + 1))
        }
        val digit = nearCurrency ?: numeric.firstOrNull()
        if (digit != null) return digit.value.replace(" ", "").let {
            if (it.contains(",") && it.substringAfterLast(',').length <= 2 && !it.contains(".")) it.replace(',', '.')
            else it.replace(",", "")
        }.toDoubleOrNull()?.takeIf { it > 0 && it.isFinite() }

        val tokens = Regex("""[\p{L}\p{N}]+""").findAll(text.replace('-', ' ')).flatMap {
            val token = it.value
            if (token.startsWith("و") && (token.drop(1) in numberWords || token.drop(1) in scales))
                sequenceOf("و", token.drop(1)) else sequenceOf(token)
        }.toList()
        val phrases = (numberWords.keys + scales.keys).sortedByDescending { it.count { c -> c == ' ' } }
        var i = 0
        var result: Double? = null
        while (i < tokens.size) {
            var current = 0.0
            var total = 0.0
            var found = false
            var j = i
            while (j < tokens.size) {
                val phrase = phrases.firstOrNull { p ->
                    val parts = p.split(' ')
                    j + parts.size <= tokens.size && tokens.subList(j, j + parts.size) == parts
                }
                if (phrase != null) {
                    val n = numberWords[phrase]
                    val scale = scales[phrase]
                    if (n != null) current += n
                    else if (scale == 100.0) current = (if (current == 0.0) 1.0 else current) * 100
                    else if (scale != null) { total += (if (current == 0.0) 1.0 else current) * scale; current = 0.0 }
                    found = true
                    j += phrase.split(' ').size
                } else if (found && tokens[j] in setOf("and", "et", "و")) j++
                else break
            }
            if (found && total + current > 0) result = total + current
            i = if (j > i) j else i + 1
        }
        return result
    }

    fun commandAmount(transcript: String): Double? {
        val text = normalize(transcript).replace(numberAccount, " ").replace(timePattern, " ")
        val digits = Regex("""(?<![\p{L}\p{N}])\d+(?:[.,]\d{1,2})?(?![\p{L}\p{N}])""")
            .findAll(text).toList()
        if (digits.size > 1) return null
        return amount(text)
    }

    private val keywords = listOf(
        "coffee" to listOf("coffee", "cafe", "café", "قهوه", "9hwa", "atay", "أتاي", "tea", "espresso", "café con leche", "kaffee", "caffè", "コーヒー", "커피", "кофе"),
        "transport" to listOf("taxi", "طاكسي", "bus", "طوبيس", "uber", "train", "tram", "fuel", "essence", "بنزين", "transport", "transporte", "zug", "trasporto", "ulaşim", "ulasim", "交通", "транспорт"),
        "groceries" to listOf("groceries", "supermarket", "market", "supermarché", "bread", "khobz", "خبز", "milk", "حليب", "comestibles", "supermercado", "lebensmittel", "spesa", "bakkal", "食料品", "식료품", "продукты", "boodschappen"),
        "bills" to listOf("bill", "rent", "electricity", "internet", "facture", "كراء", "ضو", "alquiler", "facturas", "miete", "rechnungen", "bollette", "fatura", "rechnung", "請求書", "요금", "счета", "rekening"),
        "shopping" to listOf("clothes", "shoes", "shopping", "vetements", "ملابس", "حوايج", "ropa", "compras", "kleidung", "vestiti", "alışveriş", "alisveris", "购物", "買い物", "쇼핑", "покупки"),
        "health" to listOf("doctor", "pharmacy", "medicine", "pharmacie", "طبيب", "صيدليه", "médico", "farmacia", "arzt", "apotheke", "farmaco", "eczane", "药店", "病院", "약국", "аптека"),
        "entertainment" to listOf("cinema", "movie", "game", "netflix", "سينما", "cine", "película", "kino", "film", "映画", "영화", "кино"),
        "food" to listOf("food", "meal", "lunch", "dinner", "breakfast", "restaurant", "tajine", "tagine", "tajin",
            "tanjine", "fish", "seafood", "pizza", "burger", "sandwich", "poulet", "poisson", "repas", "manger",
            "طاجين", "طاجن", "سمك", "حوت", "كولشي", "ماكله", "اكل", "غدا", "عشا", "فطور", "tajin", "hout", "lmakla",
            "ate", "eat", "mange", "comida", "desayuno", "almuerzo", "cena", "comida", "essen", "mittagessen", "cibo", "pranzo", "cena", "yemek", "食物", "午餐", "食事", "음식", "еда", "обед", "भोजन", "खाना", "كليت", "اكلت")
    )
    private val accountAliases = mapOf(
        "cash" to listOf("cash", "الكاش", "كاش", "بالكاش", "نقدا", "نقد", "especes", "liquide", "lcash", "flous", "فلوس"),
        "bank" to listOf("bank card", "card", "carte", "carte bancaire", "كارت", "كارط", "بطاقه", "البنك", "bank", "bank account"),
        "savings" to listOf("savings", "saving", "epargne", "ادخار")
    )
    private fun accountPosition(text: String, account: AccountEntity): Int? {
        val candidates = listOf(account.name) + (accountAliases[account.iconKey] ?: emptyList())
        return candidates.filter { containsPhrase(text, it) }.maxByOrNull { it.length }
            ?.let { text.indexOf(normalize(it)).takeIf { pos -> pos >= 0 } }
    }

    fun parse(transcript: String, accounts: List<AccountEntity>, expenseCategories: List<CategoryEntity>,
        incomeCategories: List<CategoryEntity>): ParsedVoiceTransaction? {
        val raw = transcript.trim()
        if (raw.isEmpty() || expenseCategories.isEmpty()) return null
        val text = normalize(raw)
        val withoutNumbers = text.replace(numberAccount, " ").replace(timePattern, " ")
        val value = amount(withoutNumbers) ?: return null
        val numbered = numberAccount.find(text)?.groupValues?.get(1)?.let {
            val ordinal = numberWords[it]?.toInt() ?: it.toIntOrNull()
            val banks = accounts.filter { a -> a.iconKey == "bank" || normalize(a.name).contains("bank") }
            ordinal?.minus(1)?.let(banks::getOrNull)
        }
        val matchedAccounts = accounts.mapNotNull { a -> accountPosition(text, a)?.let { it to a } }
            .sortedBy { it.first }.map { it.second }
        val account = numbered ?: matchedAccounts.firstOrNull()
        fun <T> exact(items: List<T>, name: (T) -> String): T? =
            items.filter { containsPhrase(text, name(it)) }.maxByOrNull { name(it).length }
        val incomeWords = listOf("received", "earned", "salary", "salaire", "recibi", "gané", "ingreso", "sueldo", "erhalten", "gehalt", "verdient",
            "ricevuto", "stipendio", "gelir", "maaş", "maas", "kazandim", "收入", "給料", "収入", "수입", "получил", "зарплата", "आय", "वेतन",
            "توصلت", "راتب", "الراتب", "خلصوني")
        val incomeIntentWord = incomeWords.any { containsPhrase(text, it) }
        val income = exact(incomeCategories) { it.name } ?: incomeCategories.firstOrNull {
            (it.iconKey == "salary" && (incomeWords + listOf("صالير", "salair", "خلصه")).any { w -> containsPhrase(text, w) }) || incomeIntentWord
        }
        val keyword = keywords.firstOrNull { (_, words) -> words.any { containsPhrase(text, it) } }?.first
        val expense = exact(expenseCategories) { it.name } ?: keyword?.let { key ->
            expenseCategories.firstOrNull { it.iconKey == key || normalize(it.name) == key }
        }
        val incomeIntent = income != null && (expense == null || incomeIntentWord)
        val date = if (listOf("yesterday", "hier", "البارح", "lbareh", "lbare7").any { containsPhrase(text, it) })
            DateUtils.addDays(DateUtils.todayEpochDay(), -1) else DateUtils.todayEpochDay()
        val clock = timePattern.find(text)
        val minutes = if (clock == null) {
            if (date == DateUtils.todayEpochDay()) DateUtils.currentTimeMinutes() else null
        } else {
            val g = clock.groupValues
            val h = (g[1].ifEmpty { g[4] }).toIntOrNull()
            val m = g[2].toIntOrNull() ?: 0
            val period = g[3].ifEmpty { g[5] }
            if (h == null || m !in 0..59 || h !in (if (period.isEmpty()) 0..23 else 1..12)) null
            else (if (period.isEmpty()) h else h % 12 + if (period == "pm") 12 else 0) * 60 + m
        }
        val note = extractNote(raw)
        val defaultCategory = expense ?: expenseCategories.first()
        val secondary = matchedAccounts.firstOrNull { it.id != account?.id }
        val transfer = account != null && secondary != null && expense == null && income == null
        val category = if (incomeIntent) income!! else defaultCategory
        return ParsedVoiceTransaction(
            type = if (incomeIntent) TransactionType.INCOME else if (transfer) TransactionType.TRANSFER else TransactionType.EXPENSE,
            amount = value, fromLabel = if (incomeIntent) category.name else account?.name ?: "Select account",
            fromIconKey = if (incomeIntent) category.iconKey else account?.iconKey ?: "cash",
            fromColorHex = if (incomeIntent) category.colorHex else account?.colorHex ?: 0xFF0F766E,
            toLabel = if (incomeIntent) account?.name ?: "Select account" else if (transfer) secondary!!.name else category.name,
            toIconKey = if (incomeIntent) account?.iconKey ?: "cash" else if (transfer) secondary!!.iconKey else category.iconKey,
            toColorHex = if (incomeIntent) account?.colorHex ?: 0xFF0F766E else if (transfer) secondary!!.colorHex else category.colorHex,
            categoryId = category.id, accountId = account?.id, toAccountId = if (transfer) secondary?.id else null,
            note = note, categoryRecognized = expense != null, dateEpochDay = date, timeMinutes = minutes)
    }

    private fun extractNote(raw: String): String {
        val verb = Regex("""(?i)(?:\b(?:i\s+)?(?:ate|eat|buy|bought|purchase|purchased|paid\s+for|ordered|spent\s+on|j['’]ai\s+(?:mangé|mange|acheté|achete|pris)|mangé|acheté|klit|chrit|srit)(?![\p{L}\p{N}])|(?:كليت|اكلت|أكلت|شريت|خديت|طلبت|كلت))\s+""")
        val match = verb.find(raw)
        var candidate = if (match != null) raw.substring(match.range.last + 1) else raw
        candidate = candidate.replace(Regex("""(?i)^(?:an?|the|un|une|du|des)\s+"""), "")
        candidate = candidate.split(Regex("""(?i)\s*(?:[,;.!،]|\s+(?:for|cost(?:s|ed)?|paid|with|using|from|on|today|yesterday|at|pour|avec|en\s+esp[eè]ces|de\s+mon|بالثمن|بشحال|من|بالكاش|بكاش|خلصت|ب|بثمن|b|mn|men|m3a|cash|mad|dirhams?|درهم|دراهم)(?![\p{L}\p{N}])|\s+[0-9٠-٩۰-۹])""")).firstOrNull().orEmpty()
        candidate = candidate.trim().take(100)
        return if (match == null && candidate == raw) "" else candidate.replaceFirstChar { it.uppercase() }
    }
}

