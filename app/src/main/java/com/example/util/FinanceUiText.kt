package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/** Arabic dashboard wording and formatting, kept separate from stored finance data. */
object FinanceUiText {
    fun isArabic(language: AssistantLanguage): Boolean = language == AssistantLanguage.ARABIC ||
        language == AssistantLanguage.DARIJA ||
        (language == AssistantLanguage.SYSTEM && Locale.getDefault().language == "ar")

    fun label(value: String, language: AssistantLanguage): String {
        if (!isArabic(language)) return value
        return when (value) {
            "Transactions" -> "المعاملات"
            "Income sources" -> "مصادر الدخل"
            "Accounts" -> "الحسابات"
            "Expenses" -> "المصروفات"
            "Total balance" -> "الرصيد الإجمالي"
            "Across all accounts" -> "في جميع الحسابات"
            "Income" -> "الدخل"
            "Add" -> "إضافة"
            "Money owed" -> "الأموال المستحقة"
            "You owe" -> "عليك"
            "Owed to you" -> "لك"
            "Today" -> "اليوم"
            "Week" -> "هذا الأسبوع"
            "Left" -> "المتبقي"
            "Overall Monthly Budget" -> "الميزانية الشهرية العامة"
            "Recent Transactions" -> "أحدث المعاملات"
            "Search all" -> "عرض الكل"
            "Collapse" -> "طيّ"
            "Expand" -> "توسيع"
            "Settings" -> "الإعدادات"
            "Analytics" -> "التحليلات"
            "Open analytics" -> "فتح التحليلات"
            else -> value
        }
    }

    fun category(name: String, iconKey: String, language: AssistantLanguage): String {
        if (!isArabic(language)) return name
        val known = when (iconKey.lowercase(Locale.ROOT)) {
            "salary" -> "الراتب"
            "freelance" -> "عمل حر"
            "gift" -> "دخل آخر"
            "cash" -> "نقد"
            "bank" -> "بطاقة بنكية"
            "savings" -> "المدخرات"
            "food" -> "الطعام"
            "transport" -> "المواصلات"
            "groceries" -> "البقالة"
            "bills" -> "الفواتير"
            "shopping" -> "التسوق"
            "health" -> "الصحة"
            "entertainment" -> "الترفيه"
            "coffee" -> "القهوة والوجبات الخفيفة"
            "other" -> "أخرى"
            else -> null
        }
        if (known != null) return known
        return when (name.trim().lowercase(Locale.ROOT)) {
            "salary" -> "الراتب"
            "freelance" -> "عمل حر"
            "other income" -> "دخل آخر"
            "cash" -> "نقد"
            "bank card" -> "بطاقة بنكية"
            "savings" -> "المدخرات"
            "food" -> "الطعام"
            "transport" -> "المواصلات"
            "groceries" -> "البقالة"
            "bills" -> "الفواتير"
            "shopping" -> "التسوق"
            "health" -> "الصحة"
            "entertainment" -> "الترفيه"
            "coffee/snacks" -> "القهوة والوجبات الخفيفة"
            "other" -> "أخرى"
            else -> name
        }
    }

    fun money(amount: Double, currencyCode: String, language: AssistantLanguage): String {
        if (!isArabic(language)) return CurrencyFormatter.format(amount, currencyCode)
        val hasFraction = abs(amount % 1.0) > 0.005 && currencyCode != "JPY"
        val number = DecimalFormat(if (hasFraction) "#,##0.##" else "#,##0", DecimalFormatSymbols(Locale.US))
            .format(abs(amount))
            .replace(",", "٬")
            .replace(".", "٫")
            .map { if (it in '0'..'9') ('٠'.code + (it.code - '0'.code)).toChar() else it }
            .joinToString("")
        val sign = if (amount < -0.005) "−" else ""
        val currency = when (currencyCode) {
            "MAD" -> "درهم"
            "USD" -> "دولار"
            "EUR" -> "يورو"
            "GBP" -> "جنيه"
            "CAD" -> "دولار كندي"
            "AED" -> "درهم إماراتي"
            "SAR" -> "ريال"
            "JPY" -> "ين"
            else -> "عملة"
        }
        return "$sign$number $currency"
    }

    fun compactMoney(amount: Double, currencyCode: String, language: AssistantLanguage): String {
        if (!isArabic(language)) return CurrencyFormatter.formatCompact(amount, currencyCode)
        val absolute = abs(amount)
        val scaled = when {
            absolute >= 1_000_000 -> "${arabicNumber(absolute / 1_000_000)} مليون"
            absolute >= 1_000 -> "${arabicNumber(absolute / 1_000)} ألف"
            else -> arabicNumber(absolute)
        }
        val sign = if (amount < 0) "−" else ""
        return "$sign$scaled ${currencyName(currencyCode)}"
    }

    fun monthYear(epochDay: Long, language: AssistantLanguage): String {
        if (!isArabic(language)) return DateUtils.formatMonthYear(epochDay)
        val locale = Locale.forLanguageTag(if (language == AssistantLanguage.DARIJA) "ar-MA" else "ar")
        return SimpleDateFormat("MMMM yyyy", locale).format(DateUtils.epochDayToMillis(epochDay))
    }

    private fun currencyName(code: String): String = when (code) {
        "MAD" -> "درهم"
        "USD" -> "دولار"
        "EUR" -> "يورو"
        "GBP" -> "جنيه"
        "CAD" -> "دولار كندي"
        "AED" -> "درهم إماراتي"
        "SAR" -> "ريال"
        "JPY" -> "ين"
        else -> "عملة"
    }

    private fun arabicNumber(value: Double): String = DecimalFormat("#,##0.#", DecimalFormatSymbols(Locale.US))
        .format(value).replace(",", "٬").replace(".", "٫")
        .map { if (it in '0'..'9') ('٠'.code + (it.code - '0'.code)).toChar() else it }
        .joinToString("")
}
