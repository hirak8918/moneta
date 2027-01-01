package dev.moneta

import java.io.IOException
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PlanTest {
    @get:Rule val folder = TemporaryFolder()
    private val plan = Plan(LocalDate.of(2027, 1, 1))

    @Test fun everyAmountAppearsOnceAndDecemberStaysLight() {
        val amounts = (0 until Plan.DAYS).map(plan::amount)
        assertEquals((1..365).toList(), amounts.sorted())
        assertEquals(66_795, amounts.sum())
        assertEquals(Plan.GOAL, amounts.sum())
        for (day in 0 until 364 step 2) {
            assertEquals(366, amounts[day] + amounts[day + 1])
        }
        val december = amounts.takeLast(31)
        assertEquals(5_673, december.sum())
        assertEquals(198, december.max())
    }

    @Test fun datesIncludeLeapDayAndExposeOutOfPlanIndices() {
        val leap = Plan(LocalDate.of(2028, 2, 28))
        assertEquals(LocalDate.of(2028, 2, 29), leap.date(1))
        assertEquals(-1, leap.index(leap.start.minusDays(1)))
        assertEquals(365, leap.index(leap.start.plusDays(365)))
        assertThrows(IllegalArgumentException::class.java) { leap.toggle(-1) }
        assertThrows(IllegalArgumentException::class.java) { leap.amount(365) }
    }

    @Test fun savingAndUndoSurviveReopening() {
        val store = SavingsStore(folder.root)
        assertNull(store.load())
        val saved = plan.toggle(0).toggle(1).toggle(364)
        assertEquals(0, plan.total)
        assertEquals(549, saved.total)
        store.save(saved)
        assertEquals(saved, SavingsStore(folder.root).load())
        store.save(saved.toggle(1))
        assertEquals(184, store.load()?.total)
    }

    @Test fun brokenRecordsAreNotTreatedAsNewPlans() {
        folder.newFile("savings").writeText("2027-01-01\n10")
        assertThrows(IOException::class.java) { SavingsStore(folder.root).load() }
    }
}
