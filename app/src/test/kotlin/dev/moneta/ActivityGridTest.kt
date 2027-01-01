package dev.moneta

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActivityGridTest {
    @Test fun mondayFirstCalendarIncludesEveryPlanDayExactlyOnce() {
        for (year in 2027..2028) {
            val plan = Plan(LocalDate.of(year, 1, 1))
            val days = (1..12).flatMap { month ->
                val cells = monthCells(plan, YearMonth.of(year, month))
                assertEquals(0, cells.size % 7)
                cells.forEachIndexed { slot, day ->
                    if (day != null) assertEquals(plan.date(day).dayOfWeek.value, slot % 7 + 1)
                }
                cells.filterNotNull()
            }
            assertEquals((0 until Plan.DAYS).toList(), days)
        }
    }

    @Test fun leapYearEndsBeforeDecember31() {
        val plan = Plan(LocalDate.of(2028, 1, 1))
        val december = monthCells(plan, YearMonth.of(2028, 12))
        assertEquals(30, december.filterNotNull().size)
        assertNull(december.last())
    }
}
