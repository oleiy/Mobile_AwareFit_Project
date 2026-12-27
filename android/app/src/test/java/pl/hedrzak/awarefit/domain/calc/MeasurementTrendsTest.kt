package pl.hedrzak.awarefit.domain.calc

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.domain.model.Measurement

class MeasurementTrendsTest {
    private val zone = ZoneId.of("Europe/Warsaw")
    private val today = LocalDate.parse("2026-12-25")

    private fun at(date: String, hour: Int = 0) = LocalDate.parse(date).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    /** Od najnowszego, tak jak w bazie. */
    private fun trends(period: TrendPeriod, vararg measurements: Pair<Long, Map<BodyMetric, Double>>) = measurementTrends(
        measurementHistory(measurements.mapIndexed { index, (time, values) -> Measurement(index.toLong(), time, values) }),
        period,
        today,
        zone,
    )

    @Test
    fun `porównuje ostatni pomiar z pierwszym w okresie`() {
        val data = arrayOf(
            at("2026-12-20") to mapOf(BodyMetric.WEIGHT to 80.4),
            at("2026-11-01") to mapOf(BodyMetric.WEIGHT to 81.0, BodyMetric.WAIST to 84.0),
            at("2026-09-25") to mapOf(BodyMetric.WEIGHT to 82.0),
            at("2026-09-24", hour = 23) to mapOf(BodyMetric.WEIGHT to 85.0, BodyMetric.WAIST to 86.0),
            at("2025-01-10") to mapOf(BodyMetric.WEIGHT to 90.0),
        )
        // 3 miesiące sięgają 25 września włącznie.
        val short = trends(TrendPeriod.MONTHS_3, *data)
        assertEquals(listOf(BodyMetric.WEIGHT, BodyMetric.WAIST), short.map { it.metric })
        assertEquals(listOf(82.0, 81.0, 80.4), short[0].points.map { it.value })
        assertEquals(-1.6, short[0].change!!, 0.0)
        assertEquals(LocalDate.parse("2026-09-25"), short[0].first.date)
        // Drugi pomiar pasa jest spoza okresu.
        assertNull(short[1].change)
        assertEquals(-4.6, trends(TrendPeriod.YEAR, *data)[0].change!!, 0.0)
        assertEquals(-2.0, trends(TrendPeriod.YEAR, *data)[1].change!!, 0.0)
        assertEquals(-9.6, trends(TrendPeriod.ALL, *data)[0].change!!, 0.0)
    }

    @Test
    fun `mały wykres wagi ma osiem ostatnich dni i pomija pomiary bez wagi`() {
        val weights = (1..10).reversed().map { at("2025-03-%02d".format(it)) to mapOf(BodyMetric.WEIGHT to 80.0 + it) }
        val history = listOf(at("2026-12-20") to mapOf(BodyMetric.WAIST to 84.0)) + weights
        fun recent(data: List<Pair<Long, Map<BodyMetric, Double>>>) = recentWeight(
            measurementHistory(data.mapIndexed { index, (time, values) -> Measurement(index.toLong(), time, values) }),
            today,
            zone,
        )
        val trend = recent(history)!!
        assertEquals((3..10).map { 80.0 + it }, trend.points.map { it.value })
        assertEquals(7.0, trend.change!!, 0.0)
        assertNull(recent(weights.takeLast(1))!!.change)
        assertNull(recent(history.take(1)))
    }

    @Test
    fun `z jednego dnia liczy się ostatni pomiar`() {
        val weight = trends(
            TrendPeriod.ALL,
            at("2026-12-20", hour = 9) to mapOf(BodyMetric.WEIGHT to 82.0),
            at("2026-12-20", hour = 8) to mapOf(BodyMetric.WEIGHT to 28.0, BodyMetric.THIGH to 39.0),
            at("2026-12-01") to mapOf(BodyMetric.WEIGHT to 82.0),
        ).first()
        assertEquals(listOf(82.0, 82.0), weight.points.map { it.value })
        assertEquals(0.0, weight.change!!, 0.0)
    }

    @Test
    fun `wzrostu i niemierzonych rzeczy nie ma`() {
        assertTrue(trends(TrendPeriod.ALL).isEmpty())
        assertTrue(trends(TrendPeriod.ALL, at("2026-12-20") to mapOf(BodyMetric.HEIGHT to 181.0)).isEmpty())
        assertTrue(trends(TrendPeriod.MONTHS_3, at("2026-01-01") to mapOf(BodyMetric.WAIST to 84.0)).isEmpty())
    }
}
