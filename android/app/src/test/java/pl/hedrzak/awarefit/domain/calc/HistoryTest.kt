package pl.hedrzak.awarefit.domain.calc

import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet

class HistoryTest {
    private val zone = ZoneId.of("Europe/Warsaw")

    private fun exercise(exerciseId: Long, vararg sets: SetValues, logType: LogType = LogType.WEIGHT_REPS) =
        WorkoutExercise(exerciseId, exerciseId, "Test", logType, sets.map { WorkoutSet(0, isDone = true, it) })

    private fun workout(
        id: Long,
        month: Int,
        day: Int,
        hour: Int,
        vararg exercises: WorkoutExercise,
        bodyWeightKg: Double? = null,
    ) = Workout(
        id = id,
        title = "Trening $id",
        planName = null,
        systemName = null,
        note = null,
        startedAt = ZonedDateTime.of(2026, month, day, hour, 0, 0, 0, zone).toInstant().toEpochMilli(),
        durationSeconds = 60,
        exercises = exercises.toList(),
        bodyWeightKg = bodyWeightKg,
    )

    @Test
    fun `miesiąc liczy się w strefie telefonu i sumuje objętość`() {
        val bench = exercise(1, SetValues(weightKg = 100.0, reps = 5))
        val months = historyMonths(
            listOf(
                workout(3, 12, 1, 0, bench),
                workout(2, 11, 30, 23, bench, bench),
                workout(1, 11, 2, 12, exercise(2, SetValues(reps = 5), logType = LogType.LOAD_REPS), bodyWeightKg = 80.0),
            ),
            zone,
        )
        assertEquals(listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11)), months.map { it.month })
        assertEquals(listOf(500.0, 1400.0), months.map { it.volumeKg })
        assertEquals(listOf(2L, 1L), months[1].workouts.map { it.workout.id })
    }

    @Test
    fun `historia ćwiczenia ma każde wystąpienie a trening liczy raz`() {
        val bench = exercise(1, SetValues(weightKg = 100.0, reps = 5))
        val other = exercise(2, SetValues(weightKg = 50.0, reps = 5))
        val month = exerciseHistory(1, listOf(workout(2, 11, 9, 12, bench, other, bench), workout(1, 11, 2, 12, bench)), zone)
            .single()
        assertEquals(listOf(2L, 2L, 1L), month.performances.map { it.workoutId })
        assertEquals(2, month.workoutCount)
    }

    @Test
    fun `panel konta sumuje wszystkie treningi`() {
        assertNull(trainingTotals(emptyList()))
        val totals = trainingTotals(
            listOf(
                // Cięższa seria w drugim treningu to rekord ciężaru, 1RM i objętości; pierwszy trening niczego nie bije.
                workout(2, 11, 9, 12, exercise(1, SetValues(weightKg = 110.0, reps = 5))),
                workout(1, 11, 2, 12, exercise(1, SetValues(weightKg = 100.0, reps = 5))),
            ),
        )
        val first = ZonedDateTime.of(2026, 11, 2, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(TrainingTotals(2, durationSeconds = 120, volumeKg = 1050.0, recordCount = 3, firstStartedAt = first), totals)
    }

    @Test
    fun `najlepsza seria zależy od trybu`() {
        fun best(logType: LogType, vararg sets: SetValues) = sets.indexOf(bestSet(logType, sets.toList()))
        // Większy ciężar wygrywa z większą objętością.
        assertEquals(1, best(LogType.WEIGHT_REPS, SetValues(weightKg = 95.0, reps = 8), SetValues(weightKg = 100.0, reps = 6)))
        assertEquals(1, best(LogType.WEIGHT_REPS, SetValues(weightKg = 95.0, reps = 7), SetValues(weightKg = 95.0, reps = 8)))
        assertEquals(0, best(LogType.REPS, SetValues(reps = 20), SetValues(reps = 15)))
        assertEquals(1, best(LogType.TIME, SetValues(durationSeconds = 45), SetValues(durationSeconds = 60)))
        assertEquals(1, best(LogType.LOAD_REPS, SetValues(assistKg = 20.0, reps = 12), SetValues(reps = 5)))
        assertEquals(0, best(LogType.LOAD_REPS, SetValues(assistKg = 10.0, reps = 5), SetValues(assistKg = 20.0, reps = 9)))
        assertEquals(
            1,
            best(
                LogType.DISTANCE_TIME,
                SetValues(distanceM = 5000, durationSeconds = 1800),
                SetValues(distanceM = 5000, durationSeconds = 1700),
            ),
        )
        assertNull(bestSet(LogType.REPS, emptyList()))
    }
}
