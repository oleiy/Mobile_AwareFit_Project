package pl.hedrzak.awarefit.domain.calc

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import pl.hedrzak.awarefit.domain.model.BodyMetric

/** Okres porównania pomiarów; bez [months] to wszystkie. */
enum class TrendPeriod(val months: Long?) { MONTHS_3(3), YEAR(12), ALL(null) }

data class TrendPoint(val date: LocalDate, val value: Double)

/** Jedna mierzona rzecz w okresie, od najstarszego pomiaru, najwyżej jeden na dzień. */
data class MetricTrend(val metric: BodyMetric, val points: List<TrendPoint>) {
    val first: TrendPoint get() = points.first()
    val last: TrendPoint get() = points.last()

    /** Od pierwszego do ostatniego pomiaru; puste = z jednego nie ma czego porównać. */
    val change: Double? get() = if (points.size > 1) roundToTenth(last.value - first.value) else null
}

/**
 * Zmiany wagi i obwodów w [period]; to, czego wtedy nie mierzono, jest pominięte. Wzrost nie służy do porównań.
 * Pomyłkę w pomiarze poprawia się następnym, więc z jednego dnia liczy się ostatni.
 */
fun measurementTrends(
    history: List<MeasurementEntry>,
    period: TrendPeriod,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
): List<MetricTrend> {
    val from = period.months?.let(today::minusMonths) ?: LocalDate.MIN
    val byDay = history.asReversed()
        .map { Instant.ofEpochMilli(it.measuredAt).atZone(zone).toLocalDate() to it.values }
        .filter { (date) -> date >= from }
    return (BodyMetric.entries - BodyMetric.HEIGHT).mapNotNull { metric ->
        val lastOfDay = LinkedHashMap<LocalDate, Double>()
        byDay.forEach { (date, values) -> values[metric]?.let { lastOfDay[date] = it.value } }
        lastOfDay.map { (date, value) -> TrendPoint(date, value) }.takeIf { it.isNotEmpty() }?.let { MetricTrend(metric, it) }
    }
}
