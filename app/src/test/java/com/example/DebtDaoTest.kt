package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.DebtDirection
import com.example.data.local.DebtEntity
import com.example.data.local.DebtPaymentEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DebtDaoTest {
    @Test fun removalSnapshotRestoresDebtAndRepayments() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = db.debtDao()
            val id = dao.insertDebt(DebtEntity(person = "Sam", direction = DebtDirection.LENT,
                amount = 100.0, accountId = 1, dateEpochDay = 10))
            assertTrue(dao.recordPayment(DebtPaymentEntity(debtId = id, amount = 40.0, accountId = 1, dateEpochDay = 11)))
            val snapshot = dao.removeWithSnapshot(id)!!
            assertNull(dao.getDebt(id))
            assertTrue(dao.getAllPaymentsOnce().isEmpty())
            dao.restoreSnapshot(snapshot)
            assertNotNull(dao.getDebt(id))
            assertEquals(40.0, dao.paidAmount(id), 0.0)
        } finally { db.close() }
    }

    @Test fun repaymentsAreLimitedAndRemovedWithTheirDebt() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = db.debtDao()
            val debt = DebtEntity(person = "Sam", direction = DebtDirection.PAYABLE, amount = 100.0,
                accountId = 1, dateEpochDay = 10, categoryId = 2)
            val id = dao.insertDebt(debt)
            val payment = DebtPaymentEntity(debtId = id, amount = 40.0, accountId = 1,
                dateEpochDay = 11, incomeCategoryId = 3)
            assertTrue(dao.recordPayment(payment))
            assertEquals(40.0, dao.paidAmount(id), 0.0)
            assertFalse(dao.recordPayment(payment.copy(amount = 61.0)))
            assertFalse(dao.recordPayment(payment.copy(dateEpochDay = 9)))
            assertTrue(dao.recordPayment(payment.copy(amount = 60.0)))
            assertFalse(dao.recordPayment(payment.copy(amount = 1.0)))
            dao.deleteDebt(debt.copy(id = id))
            assertTrue(dao.getAllPaymentsOnce().isEmpty())
        } finally {
            db.close()
        }
    }
}
