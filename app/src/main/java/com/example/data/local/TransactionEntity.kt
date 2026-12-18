package com.example.data.local

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("categoryId"), Index("dateEpochDay")]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val type: String, // "EXPENSE", "INCOME", or "TRANSFER"
    val categoryId: Long,
    val accountId: Long? = null,
    val toAccountId: Long? = null,
    val note: String = "",
    val dateEpochDay: Long,
    val timeMinutes: Int? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isSample: Boolean = false,
    @ColumnInfo(defaultValue = "''") val subcategory: String = ""
)
