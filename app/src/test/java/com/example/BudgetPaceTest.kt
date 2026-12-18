package com.example

import com.example.util.BudgetPace
import com.example.util.DateUtils
import org.junit.Assert.*
import org.junit.Test

class BudgetPaceTest {
    @Test fun dividesRemainingBudgetByDaysIncludingToday() {
        val pace = BudgetPace.calculate(3000.0, 1200.0, 100, 129, 110)!!
        assertEquals(20L, pace.daysLeft)
        assertEquals(90.0, pace.dailyAllowance, 0.001)
        assertEquals(1100.0, pace.expectedSpend, 0.001)
        assertTrue(pace.abovePace)
        assertFalse(pace.overBudget)
    }

    @Test fun lastDayAndOverspending() {
        val pace = BudgetPace.calculate(100.0, 120.0, 10, 19, 19)!!
        assertEquals(1L, pace.daysLeft)
        assertEquals(0.0, pace.dailyAllowance, 0.0)
        assertTrue(pace.overBudget)
    }

    @Test fun missingBudgetOrOutsideCycleHasNoGuide() {
        assertNull(BudgetPace.calculate(0.0, 0.0, 10, 19, 12))
        assertNull(BudgetPace.calculate(100.0, 0.0, 10, 19, 20))
        assertNull(BudgetPace.calculate(Double.NaN, 0.0, 10, 19, 12))
    }

    @Test fun customBillingCycleUsesActualCalendarDays() {
        val start = DateUtils.startOfBillingMonthEpochDay(20000, 15)
        val end = DateUtils.endOfBillingMonthEpochDay(start, 15)
        val pace = BudgetPace.calculate(1000.0, 0.0, start, end, end)!!
        assertEquals(1L, pace.daysLeft)
        assertEquals(1000.0, pace.expectedSpend, 0.001)
    }
}
