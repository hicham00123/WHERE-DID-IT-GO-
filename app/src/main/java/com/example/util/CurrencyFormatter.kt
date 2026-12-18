package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

data class CurrencyOption(
    val code: String,
    val name: String,
    val symbol: String,
    val suffixFormat: Boolean = false
)

data class CurrencyParts(
    val primaryPart: String,
    val fractionPart: String,
    val suffixPart: String
)

object CurrencyFormatter {

    val supportedCurrencies = listOf(
        CurrencyOption("MAD", "Moroccan Dirham", "MAD", suffixFormat = true),
        CurrencyOption("USD", "US Dollar", "$", suffixFormat = false),
        CurrencyOption("EUR", "Euro", "€", suffixFormat = false),
        CurrencyOption("GBP", "British Pound", "£", suffixFormat = false),
        CurrencyOption("CAD", "Canadian Dollar", "CA$", suffixFormat = false),
        CurrencyOption("AED", "UAE Dirham", "AED", suffixFormat = true),
        CurrencyOption("SAR", "Saudi Riyal", "SAR", suffixFormat = true),
        CurrencyOption("JPY", "Japanese Yen", "¥", suffixFormat = false)
    )

    fun optionFor(code: String): CurrencyOption {
        return supportedCurrencies.firstOrNull { it.code == code } ?: supportedCurrencies.first()
    }

    fun format(amount: Double, currencyCode: String, showSign: Boolean = false, isIncome: Boolean = false): String {
        val option = optionFor(currencyCode)
        val symbols = DecimalFormatSymbols(Locale.US)
        val hasFraction = abs(amount % 1.0) > 0.005 && currencyCode != "JPY"
        val pattern = if (hasFraction) "#,##0.00" else "#,##0"
        val formattedNumber = DecimalFormat(pattern, symbols).format(abs(amount))

        val signPrefix = when {
            amount < -0.005 -> "-"
            showSign && isIncome -> "+"
            showSign && !isIncome -> "-"
            else -> ""
        }

        return if (option.suffixFormat) {
            "$signPrefix$formattedNumber ${option.symbol}"
        } else {
            "$signPrefix${option.symbol}$formattedNumber"
        }
    }

    fun formatParts(
        amount: Double,
        currencyCode: String,
        alwaysShowDecimals: Boolean = true
    ): CurrencyParts {
        val option = optionFor(currencyCode)
        val symbols = DecimalFormatSymbols(Locale.US)
        val showDecimals = currencyCode != "JPY" && (alwaysShowDecimals || abs(amount % 1.0) > 0.005)
        val intPart = DecimalFormat("#,##0", symbols).format(abs(amount).toLong())
        val decimalStr = if (showDecimals) {
            val full = DecimalFormat("0.00", symbols).format(abs(amount))
            val dotIdx = full.indexOf('.')
            if (dotIdx >= 0) full.substring(dotIdx) else ""
        } else ""
        val signPrefix = if (amount < -0.005) "-" else ""
        return if (option.suffixFormat) {
            CurrencyParts(
                primaryPart = "$signPrefix$intPart",
                fractionPart = decimalStr,
                suffixPart = " ${option.symbol}"
            )
        } else {
            CurrencyParts(
                primaryPart = "$signPrefix${option.symbol}$intPart",
                fractionPart = decimalStr,
                suffixPart = ""
            )
        }
    }

    fun formatCompact(amount: Double, currencyCode: String): String {
        val option = optionFor(currencyCode)
        val absVal = abs(amount)
        val compact = when {
            absVal >= 1_000_000 -> String.format(Locale.US, "%.1fM", absVal / 1_000_000)
            absVal >= 1_000 -> String.format(Locale.US, "%.1fk", absVal / 1_000).replace(".0k", "k")
            else -> DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US)).format(absVal)
        }
        return if (option.suffixFormat) "$compact ${option.symbol}" else "${option.symbol}$compact"
    }
}
