package pl.hedrzak.awarefit.domain.calc

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** Treningi w tygodniu, do których dąży użytkownik; ustawianie dojdzie razem z Ustawieniami. */
const val WEEKLY_GOAL = 3

enum class VolumePeriod(val buckets: Int) {
    WEEKS_4(4),
    WEEKS_8(8),
    WEEKS_12(12),
    YEAR(12),
    ;

    val isMonthly: Boolean get() = this == YEAR
}

/** Jeden zapisany trening na osi czasu. */
data class DatedVolume(val date: LocalDate, val volumeKg: Double)

/** Słupek wykresu: tydzień od poniedziałku albo miesiąc. */
data class VolumeBucket(val start: LocalDate, val volumeKg: Double, val workoutCount: Int)

/** [buckets] od najstarszego; ostatni jeszcze trwa. */
data class VolumeSeries(val period: VolumePeriod, val buckets: List<VolumeBucket>) {
    val current: VolumeBucket get() = buckets.last()

    /** Ostatni pełny tydzień albo miesiąc. */
    val previous: VolumeBucket get() = buckets[buckets.lastIndex - 1]

    /** O ile procent [previous] różni się od tego przed nim; puste, gdy nie ma z czym porównać. */
    val changePercent: Double?
        get() {
            val before = buckets[buckets.lastIndex - 2].volumeKg
            return if (before > 0 && previous.volumeKg > 0) (previous.volumeKg - before) / before * 100 else null
        }

    /** Z mniej niż dwoma słupkami nie ma trendu do pokazania. */
    val hasTrend: Boolean get() = buckets.count { it.volumeKg > 0 } >= 2
}

fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

fun volumeSeries(workouts: List<DatedVolume>, period: VolumePeriod, today: LocalDate): VolumeSeries {
    fun startOf(date: LocalDate) = if (period.isMonthly) date.withDayOfMonth(1) else weekStart(date)
    val byStart = workouts.groupBy { startOf(it.date) }
    val last = startOf(today)
    val buckets = (period.buckets - 1 downTo 0).map { back ->
        val start = if (period.isMonthly) last.minusMonths(back.toLong()) else last.minusWeeks(back.toLong())
        val inside = byStart[start].orEmpty()
        VolumeBucket(start, inside.sumOf { it.volumeKg }, inside.size)
    }
    return VolumeSeries(period, buckets)
}

/**
 * Tygodnie z rzędu z co najmniej jednym treningiem. Bieżący tydzień liczy się, gdy już ma trening,
 * a dopóki trwa, jego brak passy nie zeruje (W-11).
 */
fun weeklyStreak(dates: Collection<LocalDate>, today: LocalDate): Int {
    val weeks = dates.mapTo(HashSet()) { weekStart(it) }
    val current = weekStart(today)
    var week = if (current in weeks) current else current.minusWeeks(1)
    var streak = 0
    while (week in weeks) {
        streak++
        week = week.minusWeeks(1)
    }
    return streak
}

fun workoutsInWeek(dates: Collection<LocalDate>, today: LocalDate): Int =
    dates.count { weekStart(it) == weekStart(today) }

enum class DayState { TRAINED, MISSED, TODAY, UPCOMING }

data class CalendarDay(val date: LocalDate, val state: DayState, val isToday: Boolean)

/** Kolejne dni wokół dzisiejszego: [before] wcześniejszych i [after] późniejszych. */
fun daysAround(dates: Collection<LocalDate>, today: LocalDate, before: Int, after: Int): List<CalendarDay> {
    val trained = dates.toSet()
    return (-before..after).map { offset ->
        val day = today.plusDays(offset.toLong())
        val state = when {
            day in trained -> DayState.TRAINED
            day == today -> DayState.TODAY
            day.isAfter(today) -> DayState.UPCOMING
            else -> DayState.MISSED
        }
        CalendarDay(day, state, isToday = day == today)
    }
}

/** Ile pustych pól przed pierwszym dniem miesiąca w siatce od poniedziałku. */
fun leadingBlanks(firstOfMonth: LocalDate): Int =
    ChronoUnit.DAYS.between(weekStart(firstOfMonth), firstOfMonth).toInt()

/** Okrągłe linie osi od zera: najwyżej cztery nad zerem, ostatnia nie niżej niż [max]. */
fun axisValues(max: Double): List<Double> {
    if (max <= 0) return listOf(0.0, 1.0)
    val rough = max / 4
    val magnitude = 10.0.pow(floor(log10(rough)))
    val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).first { it * magnitude >= rough - 1e-12 } * magnitude
    val lines = ceil(max / step - 1e-9).toInt()
    return (0..lines).map { it * step }
}

/** To, co kalendarz pokazuje o jednym miesiącu. */
data class CalendarMonth(
    val month: YearMonth,
    val today: LocalDate,
    val trained: Set<LocalDate> = emptySet(),
    val records: Set<LocalDate> = emptySet(),
    val workoutCount: Int = 0,
    val streakWeeks: Int = 0,
    val thisWeek: Int = 0,
) {
    val hasNext: Boolean get() = month.isBefore(YearMonth.from(today))
}

/** [dates] to dzień każdego treningu, [recordDates] dni, w których padł rekord. */
fun calendarMonth(dates: List<LocalDate>, recordDates: List<LocalDate>, month: YearMonth, today: LocalDate): CalendarMonth {
    val inMonth = dates.filter { YearMonth.from(it) == month }
    return CalendarMonth(
        month = month,
        today = today,
        trained = inMonth.toSet(),
        records = recordDates.filterTo(HashSet()) { YearMonth.from(it) == month },
        workoutCount = inMonth.size,
        streakWeeks = weeklyStreak(dates, today),
        thisWeek = workoutsInWeek(dates, today),
    )
}
