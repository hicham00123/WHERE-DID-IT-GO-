package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

object DebtDirection {
    const val LENT = "LENT"
    const val BORROWED = "BORROWED"
    const val PAYABLE = "PAYABLE"
}

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val person: String,
    val direction: String,
    val amount: Double,
    val accountId: Long,
    val dateEpochDay: Long,
    val recordInitialMovement: Boolean = true,
    val note: String = "",
    val categoryId: Long? = null
)

@Entity(
    tableName = "debt_payments",
    foreignKeys = [ForeignKey(entity = DebtEntity::class, parentColumns = ["id"],
        childColumns = ["debtId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("debtId")]
)
data class DebtPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val debtId: Long,
    val amount: Double,
    val accountId: Long,
    val dateEpochDay: Long,
    val incomeCategoryId: Long? = null
)

data class DebtSnapshot(val debt: DebtEntity, val payments: List<DebtPaymentEntity>)

@Dao
abstract class DebtDao {
    @Query("SELECT * FROM debt_payments WHERE debtId = :id")
    protected abstract suspend fun paymentsForDebt(id: Long): List<DebtPaymentEntity>

    @Transaction
    open suspend fun removeWithSnapshot(id: Long): DebtSnapshot? {
        val debt = getDebt(id) ?: return null
        val snapshot = DebtSnapshot(debt, paymentsForDebt(id))
        deleteDebt(debt)
        return snapshot
    }

    @Transaction
    open suspend fun restoreSnapshot(snapshot: DebtSnapshot) {
        insertDebt(snapshot.debt)
        snapshot.payments.forEach { insertPayment(it) }
    }
    @Query("SELECT * FROM debts ORDER BY dateEpochDay DESC, id DESC")
    abstract fun observeDebts(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debt_payments ORDER BY dateEpochDay DESC, id DESC")
    abstract fun observePayments(): Flow<List<DebtPaymentEntity>>

    @Query("SELECT * FROM debts ORDER BY dateEpochDay DESC, id DESC")
    abstract suspend fun getAllDebtsOnce(): List<DebtEntity>

    @Query("SELECT * FROM debt_payments ORDER BY dateEpochDay DESC, id DESC")
    abstract suspend fun getAllPaymentsOnce(): List<DebtPaymentEntity>

    @Query("SELECT * FROM debts WHERE id = :id")
    abstract suspend fun getDebt(id: Long): DebtEntity?

    @Query("SELECT COALESCE(SUM(amount), 0) FROM debt_payments WHERE debtId = :id")
    abstract suspend fun paidAmount(id: Long): Double

    @Insert
    abstract suspend fun insertDebt(debt: DebtEntity): Long

    @Insert
    protected abstract suspend fun insertPayment(payment: DebtPaymentEntity)

    @Delete
    abstract suspend fun deleteDebt(debt: DebtEntity)

    @Delete
    abstract suspend fun deletePayment(payment: DebtPaymentEntity)

    @Transaction
    open suspend fun recordPayment(payment: DebtPaymentEntity): Boolean {
        val debt = getDebt(payment.debtId) ?: return false
        val remaining = debt.amount - paidAmount(debt.id)
        if (!payment.amount.isFinite() || remaining <= 0.000001 || payment.amount <= 0 || payment.amount > remaining + 0.000001 ||
            payment.dateEpochDay < debt.dateEpochDay) return false
        insertPayment(payment.copy(amount = payment.amount.coerceAtMost(remaining)))
        return true
    }

    @Query("UPDATE debts SET accountId = :replacement WHERE accountId = :oldId")
    abstract suspend fun reassignDebtAccount(oldId: Long, replacement: Long)

    @Query("UPDATE debt_payments SET accountId = :replacement WHERE accountId = :oldId")
    abstract suspend fun reassignPaymentAccount(oldId: Long, replacement: Long)

    @Query("UPDATE debts SET categoryId = :replacement WHERE categoryId = :oldId")
    abstract suspend fun reassignDebtCategory(oldId: Long, replacement: Long?)

    @Query("UPDATE debt_payments SET incomeCategoryId = NULL WHERE incomeCategoryId = :oldId")
    abstract suspend fun clearPaymentIncomeCategory(oldId: Long)

    @Query("DELETE FROM debts")
    abstract suspend fun deleteAll()
}
