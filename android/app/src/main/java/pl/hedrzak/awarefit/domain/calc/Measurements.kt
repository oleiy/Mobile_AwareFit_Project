package pl.hedrzak.awarefit.domain.calc

import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.math.roundToLong
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.domain.model.Measurement

/** [change] to różnica względem poprzedniego pomiaru tej samej rzeczy; puste = nie ma z czym porównać. */
data class MeasuredValue(val value: Double, val change: Double?)

data class MeasurementEntry(val id: Long, val measuredAt: Long, val values: Map<BodyMetric, MeasuredValue>)

/**
 * Pomiary ze zmianami, od najnowszego, tak jak [measurements]. Pola są nieobowiązkowe, więc poprzednia wartość
 * może pochodzić ze starszego pomiaru niż ten tuż przed.
 */
fun measurementHistory(measurements: List<Measurement>): List<MeasurementEntry> {
    val previous = HashMap<BodyMetric, Double>()
    return measurements.asReversed().map { measurement ->
        val values = measurement.values.mapValues { (metric, value) ->
            MeasuredValue(value, previous.put(metric, value)?.let { roundToTenth(value - it) })
        }
        MeasurementEntry(measurement.id, measurement.measuredAt, values)
    }.asReversed()
}

/** Ostatnia znana wartość każdej rzeczy, także ze starszego pomiaru. */
fun latestValues(history: List<MeasurementEntry>): Map<BodyMetric, MeasuredValue> =
    BodyMetric.entries.mapNotNull { metric -> history.firstNotNullOfOrNull { it.values[metric] }?.let { metric to it } }.toMap()

/** Ostatnia waga; [change] i [previousAt] są puste, gdy to jedyny pomiar wagi. */
data class LatestWeight(val weightKg: Double, val measuredAt: Long, val change: Double?, val previousAt: Long?)

/** Pomiary bez wagi są pomijane, bo wszystkie pola są nieobowiązkowe. */
fun latestWeight(history: List<MeasurementEntry>): LatestWeight? {
    val entries = history.filter { BodyMetric.WEIGHT in it.values }
    val last = entries.firstOrNull() ?: return null
    val weight = last.values.getValue(BodyMetric.WEIGHT)
    return LatestWeight(weight.value, last.measuredAt, weight.change, entries.getOrNull(1)?.measuredAt)
}

/**
 * Chwila pomiaru z wybranego dnia. Dziś to bieżąca godzina, a wcześniej początek dnia, żeby waga liczyła się
 * już w treningu z tego dnia. Gdy tego dnia jest już pomiar ([lastThatDay]), nowy trafia tuż po nim: pomiarów
 * nie da się zmieniać, więc pomyłkę poprawia się następnym.
 */
fun measurementTime(date: LocalDate, now: ZonedDateTime, lastThatDay: Long?): Long {
    if (date == now.toLocalDate()) return now.toInstant().toEpochMilli()
    return lastThatDay?.plus(1) ?: date.atStartOfDay(now.zone).toInstant().toEpochMilli()
}

// 82,4 − 81,8 daje w pamięci 0,6000000000000085.
internal fun roundToTenth(value: Double) = (value * 10).roundToLong() / 10.0
