package com.example

import com.example.data.local.DebtAccounting
import com.example.data.local.DebtDirection
import org.junit.Assert.assertEquals
import org.junit.Test

class DebtAccountingTest {
    @Test fun movementIdsDoNotCollide() {
        assertEquals(-1L, DebtAccounting.openingRowId(1))
        assertEquals(-2L, DebtAccounting.paymentRowId(1))
        assertEquals(-3L, DebtAccounting.openingRowId(2))
        assertEquals(-4L, DebtAccounting.paymentRowId(2))
    }
    @Test fun lendingAndRepaymentReturnMoneyToAccount() {
        assertEquals(-100.0, DebtAccounting.initialAccountDelta(DebtDirection.LENT, 100.0, true), 0.0)
        assertEquals(40.0, DebtAccounting.repaymentAccountDelta(DebtDirection.LENT, 40.0), 0.0)
    }

    @Test fun borrowingAndRepaymentMoveMoneyInOppositeDirections() {
        assertEquals(100.0, DebtAccounting.initialAccountDelta(DebtDirection.BORROWED, 100.0, true), 0.0)
        assertEquals(-40.0, DebtAccounting.repaymentAccountDelta(DebtDirection.BORROWED, 40.0), 0.0)
    }

    @Test fun unpaidPurchaseOnlyAffectsAccountWhenPaid() {
        assertEquals(0.0, DebtAccounting.initialAccountDelta(DebtDirection.PAYABLE, 100.0, true), 0.0)
        assertEquals(-40.0, DebtAccounting.repaymentAccountDelta(DebtDirection.PAYABLE, 40.0), 0.0)
    }

    @Test fun existingLoanDoesNotChangeOpeningBalance() {
        assertEquals(0.0, DebtAccounting.initialAccountDelta(DebtDirection.BORROWED, 100.0, false), 0.0)
    }
}
