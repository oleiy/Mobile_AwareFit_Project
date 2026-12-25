package pl.hedrzak.awarefit.domain.calc

import java.time.LocalDate
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.domain.model.Measurement

class MeasurementsTest {
    private val measurements = listOf(
        Measurement(3, 3000, mapOf(BodyMetric.WEIGHT to 82.4, BodyMetric.WAIST to 84.0)),
        Measurement(2, 2000, mapOf(BodyMetric.WAIST to 84.0, BodyMetric.NECK to 39.0)),
        Measurement(1, 1000, mapOf(BodyMetric.WEIGHT to 81.8, BodyMetric.WAIST to 85.0)),
    )

    @Test
    fun `zmiana liczy się od poprzedniego pomiaru tej samej rzeczy`() {
        val history = measurementHistory(measurements)
        assertEquals(listOf(3L, 2L, 1L), history.map { it.id })
        // Drugi pomiar nie ma wagi, więc porównujemy z pierwszym.
        assertEquals(MeasuredValue(82.4, 0.6), history[0].values[BodyMetric.WEIGHT])
        assertEquals(MeasuredValue(84.0, 0.0), history[0].values[BodyMetric.WAIST])
        assertEquals(MeasuredValue(84.0, -1.0), history[1].values[BodyMetric.WAIST])
        assertNull(history[1].values[BodyMetric.WEIGHT])
        assertTrue(history[2].values.values.all { it.change == null })
    }

    @Test
    fun `ostatnia wartość może być ze starszego pomiaru`() {
        val latest = latestValues(measurementHistory(measurements))
        assertEquals(listOf(BodyMetric.WEIGHT, BodyMetric.WAIST, BodyMetric.NECK), latest.keys.toList())
        assertEquals(MeasuredValue(39.0, null), latest[BodyMetric.NECK])
        assertTrue(latestValues(emptyList()).isEmpty())
    }

    @Test
    fun `ostatnia waga pomija pomiary bez wagi`() {
        val history = measurementHistory(measurements)
        assertEquals(LatestWeight(82.4, measuredAt = 3000, change = 0.6, previousAt = 1000), latestWeight(history))
        assertEquals(LatestWeight(81.8, measuredAt = 1000, change = null, previousAt = null), latestWeight(history.drop(1)))
        assertNull(latestWeight(measurementHistory(listOf(measurements[1]))))
    }

    @Test
    fun `dzisiejszy pomiar ma bieżącą godzinę a wcześniejszy początek dnia`() {
        val now = ZonedDateTime.parse("2026-12-25T18:30:00+01:00[Europe/Warsaw]")
        assertEquals(now.toInstant().toEpochMilli(), measurementTime(LocalDate.parse("2026-12-25"), now, lastThatDay = 5))
        val yesterday = ZonedDateTime.parse("2026-12-24T00:00:00+01:00[Europe/Warsaw]")
        assertEquals(yesterday.toInstant().toEpochMilli(), measurementTime(LocalDate.parse("2026-12-24"), now, lastThatDay = null))
        // Poprawka pomyłki musi być nowsza niż pomyłka.
        assertEquals(101L, measurementTime(LocalDate.parse("2026-12-24"), now, lastThatDay = 100))
    }
}
