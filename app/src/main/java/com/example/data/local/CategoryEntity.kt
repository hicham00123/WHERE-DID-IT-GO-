package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object TransactionType {
    const val EXPENSE = "EXPENSE"
    const val INCOME = "INCOME"
    const val TRANSFER = "TRANSFER"
    const val DEBT_IN = "DEBT_IN"
    const val DEBT_OUT = "DEBT_OUT"
}

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val monthlyBudget: Double? = null,
    val type: String = TransactionType.EXPENSE,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)
