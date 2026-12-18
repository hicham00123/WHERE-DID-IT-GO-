package com.example

import com.example.data.local.*
import com.example.util.AssistantCommand
import com.example.util.AssistantCommands
import org.junit.Assert.*
import org.junit.Test

class AssistantCommandsTest {
    private val cash = AccountEntity(1, "Cash", "cash", 0)
    private val bank = AccountEntity(2, "Bank Card", "bank", 0)
    private val food = CategoryEntity(1, "Food", "food", 0)
    private val debt = DebtEntity(3, "Youssef", DebtDirection.LENT, 100.0, 1, 100)
    private fun parse(text: String, focused: Long? = null, debts: List<Pair<DebtEntity, Double>> = listOf(debt to 100.0)) =
        AssistantCommands.parse(text, listOf(cash, bank), listOf(food), emptyList(), debts, focused)

    @Test fun transferRequiresExplicitDirectionAndAmount() {
        val result = parse("Transfer 50 from Cash to Bank Card") as AssistantCommand.Transfer
        assertEquals(cash.id, result.from.id)
        assertEquals(bank.id, result.to.id)
        assertEquals(50.0, result.amount, 0.001)
        assertTrue(parse("Transfer 50 from Cash to Cash") is AssistantCommand.Clarify)
        assertTrue(parse("Transfer from Cash to Bank Card") is AssistantCommand.Clarify)
    }

    @Test fun removalRequiresUniqueDebtOrExplicitFocus() {
        assertTrue(parse("Remove debt Youssef") is AssistantCommand.RemoveDebt)
        assertTrue(parse("Remove this debt", 3) is AssistantCommand.RemoveDebt)
        assertTrue(parse("Remove debt someone else", 3) is AssistantCommand.Clarify)
        assertTrue(parse("Remove debt Youssef", debts = listOf(debt to 100.0, debt.copy(id = 4) to 50.0)) is AssistantCommand.Clarify)
        assertTrue(parse("Don't remove debt Youssef") is AssistantCommand.Clarify)
    }

    @Test fun repaymentsAreBoundedByOutstandingAmount() {
        assertTrue(parse("Pay debt Youssef 50 from Cash") is AssistantCommand.Repay)
        assertTrue(parse("Pay debt Youssef 150 from Cash") is AssistantCommand.Clarify)
        assertTrue(parse("Settle Youssef from Cash") is AssistantCommand.Repay)
    }

    @Test fun supportsArabicDigitsAndNavigation() {
        assertTrue(parse("حول ٥٠ من كاش الى البنك") is AssistantCommand.Transfer)
        assertEquals(AssistantCommand.Analytics, parse("Show analytics"))
        assertEquals(AssistantCommand.Debts, parse("Show debts"))
    }

    @Test fun removesOnlyUniqueNamedTransactions() {
        val tx = TransactionEntity(id = 8, amount = 20.0, type = TransactionType.EXPENSE,
            categoryId = food.id, accountId = cash.id, note = "Tagine", dateEpochDay = 100)
        fun command(items: List<TransactionEntity>) = AssistantCommands.parse("Remove Tagine", listOf(cash, bank),
            listOf(food), emptyList(), emptyList(), transactions = items)
        assertTrue(command(listOf(tx)) is AssistantCommand.RemoveTransaction)
        assertTrue(command(listOf(tx, tx.copy(id = 9))) is AssistantCommand.Clarify)
    }

    @Test fun addsAnExpenseFromACommand() {
        val result = parse("Add 20 for tagine from Cash") as AssistantCommand.Expense
        assertEquals(20.0, result.entry.amount, 0.001)
        assertEquals(cash.id, result.entry.accountId)
        assertEquals("tagine", result.entry.note)
        assertTrue(parse("Add 20 from Cash") is AssistantCommand.Clarify)
        assertTrue(parse("I ate 2 tagine for 20 from Cash") is AssistantCommand.Clarify)
        assertTrue(parse("Balance of Unknown") is AssistantCommand.Clarify)
    }
}
