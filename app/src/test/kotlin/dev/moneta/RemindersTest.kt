package dev.moneta

import java.time.LocalTime
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemindersTest {
    private val now = ZonedDateTime.parse("2027-01-01T18:00+05:30[Asia/Kolkata]")
    private val plan = Plan(now.toLocalDate())
    private val at = LocalTime.of(20, 0)

    @Test fun skipsRecordedAndElapsedDatesAndStopsAtTheEnd() {
        assertEquals(now.withHour(20), nextReminder(plan, now, at))
        val tomorrow = now.plusDays(1).withHour(20)
        assertEquals(tomorrow, nextReminder(plan.toggle(0), now, at))
        assertEquals(tomorrow, nextReminder(plan, now.withHour(20), at))
        assertEquals(tomorrow, nextReminder(Plan(tomorrow.toLocalDate()), now, at))
        assertNull(nextReminder(plan, now.plusDays(364).withHour(20), at))
    }

    @Test fun preservesLocalHourAcrossDaylightSavingChange() {
        val before = ZonedDateTime.parse("2027-03-13T21:00-05:00[America/New_York]")
        val after = ZonedDateTime.parse("2027-03-14T20:00-04:00[America/New_York]")
        assertEquals(after, nextReminder(plan, before, at))
    }

    @Test fun changingTimeAfterDeliveryDoesNotSendAgainToday() {
        val sent = now.toLocalDate().toEpochDay()
        assertEquals(now.plusDays(1).withHour(20), nextReminder(plan, now, at, sent))
        assertEquals(now.plusDays(2).withHour(20), nextReminder(plan.toggle(1), now, at, sent))
        assertEquals(now.withHour(20), nextReminder(plan, now, at, sent - 1))
    }
}
