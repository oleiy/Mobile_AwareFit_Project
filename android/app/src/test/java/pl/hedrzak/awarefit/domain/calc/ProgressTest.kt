package pl.hedrzak.awarefit.domain.calc

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.Workout

class ProgressTest {
    private fun day(text: String) = LocalDate.parse(text)

    // Czwartek.
    private val today = day("2027-01-07")

    @Test
    fun `tydzień zaczyna się w poniedziałek i przechodzi przez przełom roku`() {
        assertEquals(day("2026-12-28"), weekStart(day("2027-01-03")))
        assertEquals(day("2027-01-04"), weekStart(day("2027-01-04")))
        val series = volumeSeries(
            listOf(
                DatedVolume(day("2026-12-31"), 1000.0),
                DatedVolume(day("2027-01-03"), 500.0),
                DatedVolume(day("2027-01-04"), 200.0),
            ),
            VolumePeriod.WEEKS_4,
            today,
        )
        assertEquals(listOf(0.0, 0.0, 1500.0, 200.0), series.buckets.map { it.volumeKg })
        assertEquals(2, series.previous.workoutCount)
    }

    @Test
    fun `rok dzieli na miesiące przez przełom roku`() {
        val series = volumeSeries(
            listOf(DatedVolume(day("2026-02-01"), 100.0), DatedVolume(day("2026-12-31"), 300.0)),
            VolumePeriod.YEAR,
            today,
        )
        assertEquals(day("2026-02-01"), series.buckets.first().start)
        assertEquals(day("2027-01-01"), series.current.start)
        assertEquals(100.0, series.buckets.first().volumeKg, 0.0)
        assertEquals(300.0, series.previous.volumeKg, 0.0)
    }

    @Test
    fun `zmiana procentowa porównuje dwa ostatnie pełne tygodnie`() {
        val series = volumeSeries(
            listOf(DatedVolume(day("2026-12-22"), 1000.0), DatedVolume(day("2026-12-29"), 1200.0)),
            VolumePeriod.WEEKS_4,
            today,
        )
        assertEquals(20.0, series.changePercent!!, 1e-9)
        assertTrue(series.hasTrend)
    }

    @Test
    fun `bez danych nie ma trendu ani procentów`() {
        val series = volumeSeries(emptyList(), VolumePeriod.WEEKS_8, today)
        assertEquals(8, series.buckets.size)
        assertNull(series.changePercent)
        assertFalse(series.hasTrend)
    }

    @Test
    fun `bieżący tydzień bez treningu nie zeruje passy`() {
        val dates = listOf(day("2026-12-23"), day("2026-12-30"))
        assertEquals(2, weeklyStreak(dates, today))
        assertEquals(3, weeklyStreak(dates + day("2027-01-05"), today))
    }

    @Test
    fun `tydzień przerwy kończy passę`() {
        assertEquals(1, weeklyStreak(listOf(day("2026-12-15"), day("2026-12-29")), today))
        assertEquals(0, weeklyStreak(listOf(day("2026-12-15")), today))
        assertEquals(0, weeklyStreak(emptyList(), today))
    }

    @Test
    fun `dni wokół dzisiejszego mają cztery stany`() {
        val days = daysAround(listOf(day("2027-01-04")), today, before = 3, after = 3)
        assertEquals(
            listOf(
                DayState.TRAINED, DayState.MISSED, DayState.MISSED, DayState.TODAY,
                DayState.UPCOMING, DayState.UPCOMING, DayState.UPCOMING,
            ),
            days.map { it.state },
        )
        assertEquals(today, days.single { it.isToday }.date)
        assertEquals(today, days[3].date)
        assertEquals(1, workoutsInWeek(listOf(day("2027-01-04"), day("2026-12-31")), today))
    }

    @Test
    fun `siatka miesiąca i oś wykresu`() {
        // 1 stycznia 2027 to piątek.
        assertEquals(4, leadingBlanks(day("2027-01-01")))
        assertEquals(listOf(0.0, 10.0, 20.0, 30.0), axisValues(24.6))
        assertEquals(listOf(0.0, 0.2, 0.4, 0.6000000000000001), axisValues(0.6))
        assertEquals(listOf(0.0, 1.0), axisValues(0.0))
        assertTrue(axisValues(12.4).size <= 5 && axisValues(12.4).last() >= 12.4)
    }

    @Test
    fun `kalendarz bierze tylko dni z wybranego miesiąca`() {
        val dates = listOf(day("2026-12-31"), day("2027-01-04"), day("2027-01-04"))
        val month = calendarMonth(dates, listOf(day("2026-12-31"), day("2027-01-04")), YearMonth.of(2027, 1), today)
        assertEquals(setOf(day("2027-01-04")), month.trained)
        assertEquals(setOf(day("2027-01-04")), month.records)
        assertEquals(2, month.workoutCount)
        assertFalse(month.hasNext)
        val before = calendarMonth(dates, emptyList(), YearMonth.of(2026, 12), today)
        assertTrue(before.hasNext)
    }

    @Test
    fun `dzień treningu wynika ze strefy telefonu`() {
        // 23:30 UTC w sylwestra to w Warszawie już nowy rok.
        val workout = Workout(1, "T", null, null, null, Instant.parse("2026-12-31T23:30:00Z").toEpochMilli(), 60, emptyList(), null)
        assertEquals(day("2027-01-01"), datedVolumes(listOf(workout), ZoneId.of("Europe/Warsaw")).single().date)
        assertEquals(day("2026-12-31"), datedVolumes(listOf(workout), ZoneId.of("UTC")).single().date)
    }

    @Test
    fun `treningi bez kilogramów nie dają trendu ani procentów`() {
        val bodyweight = volumeSeries(
            listOf(DatedVolume(day("2026-12-22"), 0.0), DatedVolume(day("2026-12-29"), 0.0)),
            VolumePeriod.WEEKS_4,
            today,
        )
        assertFalse(bodyweight.hasTrend)
        val emptyLast = volumeSeries(listOf(DatedVolume(day("2026-12-22"), 500.0)), VolumePeriod.WEEKS_4, today)
        assertNull(emptyLast.changePercent)
    }
}
