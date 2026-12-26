package pl.hedrzak.awarefit.domain.calc

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.MuscleProfile
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.RecordType
import pl.hedrzak.awarefit.domain.model.TrainedGroup
import pl.hedrzak.awarefit.domain.model.Workout

/** Najlepszy wynik w ćwiczeniu w poprzednim miesiącu i w tym. */
data class MonthProgress(
    val exerciseName: String,
    val logType: LogType,
    val type: RecordType,
    val before: Double,
    val now: Double,
) {
    val percent: Double get() = (now - before) / before * 100
}

/** Różnica do poprzedniego miesiąca. */
data class MonthComparison(
    val month: YearMonth,
    val workoutDifference: Int,
    /** Puste = poprzednio nie było kilogramów, więc nie ma czego dzielić. */
    val volumePercent: Double?,
)

data class MonthSummary(
    val month: YearMonth,
    /** Miesiąc jeszcze trwa, więc porównanie obejmuje te same dni poprzedniego. */
    val isCurrent: Boolean,
    val workoutCount: Int,
    val setCount: Int,
    val volumeKg: Double,
    val durationSeconds: Long,
    /** Tygodnie, w których udało się osiągnąć cel. */
    val goalWeeks: Int,
    val recordCount: Int,
    val bestRecord: PersonalRecord?,
    /** Partia z największą liczbą serii; puste, gdy było samo cardio. */
    val topGroup: TrainedGroup?,
    /** Puste = żadne ćwiczenie nie poszło w górę albo nie ma z czym porównać. */
    val bestProgress: MonthProgress?,
    /** Puste = w poprzednim miesiącu nie było treningu. */
    val comparison: MonthComparison?,
)

/** [records] to rekordy z całej historii, bo o rekordzie decydują też treningi sprzed miesiąca. */
fun monthSummary(
    workouts: List<Workout>,
    records: List<PersonalRecord>,
    profile: MuscleProfile,
    month: YearMonth,
    weeklyGoal: Int,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
): MonthSummary {
    fun dateOf(time: Long) = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
    fun volumeOf(items: List<Workout>) = items.sumOf { workoutVolumeKg(it.exercises, it.bodyWeightKg) }
    val inMonth = workouts.filter { YearMonth.from(dateOf(it.startedAt)) == month }
    val isCurrent = month == YearMonth.from(today)
    val before = month.minusMonths(1)
    val wholePrevious = workouts.filter { YearMonth.from(dateOf(it.startedAt)) == before }
    val previous = wholePrevious.filter { !isCurrent || dateOf(it.startedAt).dayOfMonth <= today.dayOfMonth }
    val monthRecords = records.filter { YearMonth.from(dateOf(it.startedAt)) == month }
    val volume = volumeOf(inMonth)
    val previousVolume = volumeOf(previous)
    return MonthSummary(
        month = month,
        isCurrent = isCurrent,
        workoutCount = inMonth.size,
        setCount = inMonth.sumOf { workout -> workout.exercises.sumOf { it.doneSets.size } },
        volumeKg = volume,
        durationSeconds = inMonth.sumOf { it.durationSeconds },
        goalWeeks = goalWeeks(workouts.map { dateOf(it.startedAt) }, month, weeklyGoal),
        recordCount = monthRecords.size,
        bestRecord = bestRecord(monthRecords),
        topGroup = trainedBalance(inMonth, profile, month.lengthOfMonth(), month.atEndOfMonth(), zone).trained.firstOrNull(),
        bestProgress = bestProgress(inMonth, wholePrevious, zone),
        comparison = if (previous.isEmpty()) {
            null
        } else {
            MonthComparison(
                month = before,
                workoutDifference = inMonth.size - previous.size,
                volumePercent = if (previousVolume > 0) (volume - previousVolume) / previousVolume * 100 else null,
            )
        },
    )
}

/** Tydzień należy do miesiąca, w którym się kończy, więc żaden nie liczy się dwa razy. */
private fun goalWeeks(dates: List<LocalDate>, month: YearMonth, weeklyGoal: Int): Int =
    dates.groupingBy { weekStart(it) }.eachCount().count { (monday, count) ->
        count >= weeklyGoal && YearMonth.from(monday.with(TemporalAdjusters.next(DayOfWeek.SUNDAY))) == month
    }

/** Największa poprawa w procentach. Najpierw 1RM, bo łączy ciężar i powtórzenia; sama objętość serii skacze najbardziej. */
private fun bestRecord(records: List<PersonalRecord>): PersonalRecord? {
    val oneRepMax = records.filter { it.type == RecordType.ONE_REP_MAX }
    return oneRepMax.ifEmpty { records }.maxByOrNull { it.gain / it.previous }
}

/** Najlepszy wynik miesiąca wobec najlepszego z poprzedniego; dzięki temu jeden lekki trening niczego nie zawyża. */
private fun bestProgress(workouts: List<Workout>, previous: List<Workout>, zone: ZoneId): MonthProgress? {
    fun progressOf(exerciseId: Long, items: List<Workout>) =
        exerciseProgress(exerciseHistory(exerciseId, items, zone).flatMap { it.performances }, limit = Int.MAX_VALUE)
    val improved = workouts.flatMap { it.exercises }.distinctBy { it.exerciseId }.mapNotNull { exercise ->
        val now = progressOf(exercise.exerciseId, workouts).firstOrNull() ?: return@mapNotNull null
        val before = progressOf(exercise.exerciseId, previous).find { it.type == now.type } ?: return@mapNotNull null
        MonthProgress(
            exercise.name,
            exercise.logType,
            now.type,
            before = before.points.maxOf { it.value },
            now = now.points.maxOf { it.value },
        ).takeIf { it.before > 0 && it.now > it.before }
    }
    // Sam ciężar mówi mniej, bo mógł wzrosnąć kosztem powtórzeń.
    return improved.filter { it.type == RecordType.ONE_REP_MAX }.ifEmpty { improved }.maxByOrNull { it.percent }
}
