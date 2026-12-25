package pl.hedrzak.awarefit.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class PeriodFilterTest {
    private val warsaw = ZoneId.of("Europe/Warsaw")
    private fun time(text: String) = Instant.parse(text).toEpochMilli()

    @Test
    fun `zakres obejmuje oba końce w strefie telefonu`() {
        val range = PeriodFilter.Range(LocalDate.parse("2026-11-12"), LocalDate.parse("2026-11-19"))
        assertFalse(range.contains(time("2026-11-11T22:59:59Z"), warsaw))
        assertTrue(range.contains(time("2026-11-11T23:00:00Z"), warsaw))
        assertTrue(range.contains(time("2026-11-19T22:59:59Z"), warsaw))
        assertFalse(range.contains(time("2026-11-19T23:00:00Z"), warsaw))
    }

    @Test
    fun `miesiąc kończy się swoim ostatnim dniem`() {
        val month = PeriodFilter.Month(YearMonth.of(2028, 2))
        assertTrue(month.contains(time("2028-02-29T12:00:00Z"), warsaw))
        assertFalse(month.contains(time("2028-03-01T12:00:00Z"), warsaw))
        assertFalse(month.contains(time("2027-02-10T12:00:00Z"), warsaw))
    }

    @Test
    fun `zapis i odczyt dają ten sam filtr`() {
        listOf(
            PeriodFilter.Month(YearMonth.of(2026, 11)),
            PeriodFilter.Range(LocalDate.parse("2026-12-28"), LocalDate.parse("2027-01-03")),
        ).forEach { assertEquals(it, PeriodFilter.decode(it.encode())) }
        assertNull(PeriodFilter.decode(null))
    }
}
