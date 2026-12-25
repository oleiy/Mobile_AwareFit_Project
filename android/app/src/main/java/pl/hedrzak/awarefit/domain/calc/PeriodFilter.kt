package pl.hedrzak.awarefit.domain.calc

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Filtr listy po miesiącu albo po zakresie dni; oba końce zakresu należą do niego. */
sealed interface PeriodFilter {
    val from: LocalDate
    val to: LocalDate

    data class Month(val month: YearMonth) : PeriodFilter {
        override val from: LocalDate get() = month.atDay(1)
        override val to: LocalDate get() = month.atEndOfMonth()
    }

    data class Range(override val from: LocalDate, override val to: LocalDate) : PeriodFilter

    /** Czy [time] w strefie telefonu wypada w wybranych dniach. */
    fun contains(time: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean =
        Instant.ofEpochMilli(time).atZone(zone).toLocalDate() in from..to

    /** Zapis do stanu ekranu: „2026-11” albo „2026-11-12/2026-11-19”. */
    fun encode(): String = when (this) {
        is Month -> month.toString()
        is Range -> "$from/$to"
    }

    companion object {
        fun decode(text: String?): PeriodFilter? = when {
            text == null -> null
            '/' in text -> Range(LocalDate.parse(text.substringBefore('/')), LocalDate.parse(text.substringAfter('/')))
            else -> Month(YearMonth.parse(text))
        }
    }
}
