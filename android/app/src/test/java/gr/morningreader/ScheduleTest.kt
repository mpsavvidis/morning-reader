package gr.morningreader

import gr.morningreader.work.Schedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ScheduleTest {
    private fun next(s: String) = Schedule.next(Instant.parse(s)).toString()

    @Test fun winterSlots() { // Αθήνα = UTC+2
        assertEquals("2026-12-23T04:00:00Z", next("2026-12-23T03:59:59Z"))
        assertEquals("2026-12-23T06:00:00Z", next("2026-12-23T04:00:00Z"))
        assertEquals("2026-12-23T10:00:00Z", next("2026-12-23T07:00:00Z"))
        assertEquals("2026-12-24T04:00:00Z", next("2026-12-23T10:00:00Z"))
    }

    @Test fun summerTimeChange() { // 28/3/2027: UTC+2 -> UTC+3
        assertEquals("2027-03-28T03:00:00Z", next("2027-03-27T20:00:00Z"))
    }

    @Test fun staleness() {
        val now = Instant.parse("2026-12-23T05:00:00Z")
        assertTrue(Schedule.isStale(null, now))
        assertTrue(Schedule.isStale(Instant.parse("2026-12-23T03:00:00Z"), now))
        assertFalse(Schedule.isStale(Instant.parse("2026-12-23T04:01:00Z"), now))
    }
}
