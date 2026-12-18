package com.example.data.local

object DebtAccounting {
    fun paymentRowId(id: Long): Long = -2 * id
    fun openingRowId(id: Long): Long = -(2 * id - 1)
    fun initialAccountDelta(direction: String, amount: Double, recordMovement: Boolean): Double {
        if (!recordMovement) return 0.0
        return when (direction) {
            DebtDirection.LENT -> -amount
            DebtDirection.BORROWED -> amount
            else -> 0.0
        }
    }

    fun repaymentAccountDelta(direction: String, amount: Double): Double =
        if (direction == DebtDirection.LENT) amount else -amount
}
