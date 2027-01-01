package dev.moneta

import org.junit.Assert.assertEquals
import org.junit.Test

class StarPromptTest {
    @Test fun countsOnlyThreeDistinctLaterDaysOfUse() {
        assertEquals(3, remainingDays(3, 10, 10))
        assertEquals(3, remainingDays(3, 10, 9))
        assertEquals(2, remainingDays(3, 10, 18))
        assertEquals(2, remainingDays(2, 18, 18))
        assertEquals(1, remainingDays(2, 18, 19))
        assertEquals(0, remainingDays(1, 19, 24))
        assertEquals(0, remainingDays(0, 24, 25))
    }
}
