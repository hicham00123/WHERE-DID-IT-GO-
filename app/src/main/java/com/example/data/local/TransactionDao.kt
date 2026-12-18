package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dateEpochDay DESC, createdAtMillis DESC, id DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateEpochDay DESC, createdAtMillis DESC, id DESC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("UPDATE transactions SET amount = :newAmount, isSample = :isSample WHERE id = :id AND amount = :expectedAmount")
    suspend fun changeAmountIfCurrent(id: Long, expectedAmount: Double, newAmount: Double, isSample: Boolean): Int

    @Query("DELETE FROM transactions WHERE id = :id AND amount = :expectedAmount")
    suspend fun deleteIfCurrent(id: Long, expectedAmount: Double): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun restoreIfMissing(transaction: TransactionEntity): Long

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE transactions SET categoryId = :fallbackCategoryId WHERE categoryId = :oldCategoryId")
    suspend fun reassignCategory(oldCategoryId: Long, fallbackCategoryId: Long)

    @Query("UPDATE transactions SET accountId = :fallbackAccountId WHERE accountId = :oldAccountId")
    suspend fun reassignFromAccount(oldAccountId: Long, fallbackAccountId: Long)

    @Query("UPDATE transactions SET toAccountId = :fallbackAccountId WHERE toAccountId = :oldAccountId")
    suspend fun reassignToAccount(oldAccountId: Long, fallbackAccountId: Long)

    @Query("DELETE FROM transactions WHERE isSample = 1")
    suspend fun deleteSampleTransactions()

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
