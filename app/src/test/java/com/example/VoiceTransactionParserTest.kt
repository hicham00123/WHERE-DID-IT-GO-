package com.example

import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionType
import com.example.util.DateUtils
import com.example.util.VoiceTransactionParser
import org.junit.Assert.*
import org.junit.Test

class VoiceTransactionParserTest {
    private val accounts = listOf(
        AccountEntity(1, "Cash", "cash", 0),
        AccountEntity(2, "Bank Card", "bank", 0),
        AccountEntity(3, "Bank Two", "bank", 0)
    )
    private val expenses = listOf(
        CategoryEntity(10, "Other", "other", 0),
        CategoryEntity(11, "Food", "food", 0),
        CategoryEntity(12, "Transport", "transport", 0)
    )

    @Test fun tajineUsesFoodAndFirstBank() {
        val parsed = VoiceTransactionParser.parse(
            "I ate tajine cost me 20 dirhams. Add that to my bank account number one",
            accounts, expenses, emptyList()
        )!!
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals(20.0, parsed.amount, 0.001)
        assertEquals(11L, parsed.categoryId)
        assertEquals(2L, parsed.accountId)
        assertEquals("Tajine", parsed.note)
        assertEquals(DateUtils.todayEpochDay(), parsed.dateEpochDay)
        assertNotNull(parsed.timeMinutes)
    }

    @Test fun accountNumberAndClockDoNotBecomeAmount() {
        val parsed = VoiceTransactionParser.parse(
            "I bought a taxi for 35.50 MAD yesterday at 14:30 from bank account number two",
            accounts, expenses, emptyList()
        )!!
        assertEquals(35.50, parsed.amount, 0.001)
        assertEquals(3L, parsed.accountId)
        assertEquals(12, parsed.categoryId)
        assertEquals(870, parsed.timeMinutes)
        assertEquals(DateUtils.addDays(DateUtils.todayEpochDay(), -1), parsed.dateEpochDay)
    }

    @Test fun darijaArabicNamesAndCash() {
        val parsed = VoiceTransactionParser.parse("كليت طاجين ب 20 درهم وخلصت بالكاش", accounts, expenses, emptyList())!!
        assertEquals(20.0, parsed.amount, 0.001)
        assertEquals(1L, parsed.accountId)
        assertEquals(11L, parsed.categoryId)
        assertEquals("طاجين", parsed.note)
    }

    @Test fun arabicDigitsAndSeafood() {
        val parsed = VoiceTransactionParser.parse("أكلت سمك ٧٠ درهم من الكاش", accounts, expenses, emptyList())!!
        assertEquals(70.0, parsed.amount, 0.001)
        assertEquals(1L, parsed.accountId)
        assertEquals(11L, parsed.categoryId)
        assertEquals("سمك", parsed.note)
    }

    @Test fun frenchArticleIsNotThePrice() {
        val parsed = VoiceTransactionParser.parse("J’ai mangé un tajine pour vingt dirhams en espèces", accounts, expenses, emptyList())!!
        assertEquals(20.0, parsed.amount, 0.001)
        assertEquals(1L, parsed.accountId)
        assertEquals(11L, parsed.categoryId)
        assertEquals("Tajine", parsed.note)
    }

    @Test fun unknownAccountRequiresReview() {
        val parsed = VoiceTransactionParser.parse("I bought fish for 70 dirhams", accounts, expenses, emptyList())!!
        assertEquals(70.0, parsed.amount, 0.001)
        assertEquals("Fish", parsed.note)
        assertNull(parsed.accountId)
    }
}
