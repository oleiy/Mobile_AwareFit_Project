package pl.hedrzak.awarefit.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.RecordType
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet

class ExerciseProgressTest {
    private fun lift(weight: Double, reps: Int) = SetValues(weightKg = weight, reps = reps)

    private fun exercise(logType: LogType, vararg sets: SetValues) =
        WorkoutExercise(0, 1, "Test", logType, sets.map { WorkoutSet(1, isDone = true, it) })

    private fun workout(id: Long, vararg exercises: WorkoutExercise) =
        Workout(id, "Trening $id", null, null, null, id * 1000, 60, exercises.toList(), bodyWeightKg = null)

    private fun progress(vararg workouts: Workout) =
        exerciseProgress(exerciseHistory(1, workouts.sortedByDescending { it.startedAt }).flatMap { it.performances })

    @Test
    fun `wyniki idą od najstarszego, a zmiana liczy się od pierwszego`() {
        val result = progress(
            workout(1, exercise(LogType.WEIGHT_REPS, lift(100.0, 5), lift(90.0, 8))),
            workout(2, exercise(LogType.WEIGHT_REPS, lift(110.0, 5))),
        )
        assertEquals(listOf(RecordType.ONE_REP_MAX, RecordType.WEIGHT, RecordType.VOLUME), result.map { it.type })
        assertEquals(listOf(100.0, 110.0), result[1].points.map { it.value })
        assertEquals(10.0, result[1].change, 1e-9)
        assertEquals(10.0, result[1].changePercent, 1e-9)
        assertEquals(listOf(720.0, 550.0), result[2].points.map { it.value })
    }

    @Test
    fun `powtórzone ćwiczenie w treningu to jeden punkt`() {
        val result = progress(
            workout(1, exercise(LogType.WEIGHT_REPS, lift(80.0, 5)), exercise(LogType.WEIGHT_REPS, lift(85.0, 5))),
        )
        assertEquals(listOf(85.0), result.first { it.type == RecordType.WEIGHT }.points.map { it.value })
        assertFalse(result.first().hasTrend)
    }

    @Test
    fun `trening bez 1RM nie daje punktu, a wykres ma najwyżej osiem ostatnich`() {
        val result = progress(
            *(1L..10L).map { workout(it, exercise(LogType.WEIGHT_REPS, lift(it.toDouble(), if (it == 10L) 12 else 5))) }.toTypedArray(),
        ).associateBy { it.type }
        assertEquals((2L..9L).map { it * 1000 }, result.getValue(RecordType.ONE_REP_MAX).points.map { it.startedAt })
        assertEquals((3L..10L).map { it * 1000 }, result.getValue(RecordType.WEIGHT).points.map { it.startedAt })
    }

    @Test
    fun `ćwiczenie na czas ma tylko czas, a brak historii nic`() {
        assertEquals(listOf(RecordType.TIME), progress(workout(1, exercise(LogType.TIME, SetValues(durationSeconds = 60)))).map { it.type })
        assertTrue(progress().isEmpty())
    }

    @Test
    fun `bez wyboru pokazujemy ćwiczenie z największej liczby treningów`() {
        fun of(id: Long) = exercise(LogType.WEIGHT_REPS, lift(80.0, 5)).copy(exerciseId = id)
        // Dwa razy w jednym treningu to nadal jeden trening.
        assertEquals(7L, mostTrainedExerciseId(listOf(workout(1, of(7)), workout(2, of(7)), workout(3, of(8), of(8), of(8)))))
        assertEquals(8L, mostTrainedExerciseId(listOf(workout(1, of(7)), workout(2, of(8)))))
        assertEquals(null, mostTrainedExerciseId(emptyList()))
    }

    @Test
    fun `oś obejmuje wyniki okrągłymi liniami`() {
        assertEquals(listOf(125.0, 130.0, 135.0, 140.0, 145.0), axisValuesBetween(128.2, 142.8))
        listOf(100.0 to 100.0, 0.5 to 97.0, 12.0 to 13.0, 60.0 to 61.3, 1.25 to 1.25).forEach { (min, max) ->
            val axis = axisValuesBetween(min, max)
            assertTrue("$min–$max: $axis", axis.size in 2..5 && axis.first() in 0.0..min && axis.last() >= max)
        }
    }
}
