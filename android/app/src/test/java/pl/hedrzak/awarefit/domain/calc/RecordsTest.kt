package pl.hedrzak.awarefit.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.RecordType
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet

class RecordsTest {
    private var lastSetId = 0L

    private fun exercise(logType: LogType, vararg sets: SetValues, exerciseId: Long = 1) =
        WorkoutExercise(0, exerciseId, "Test", logType, sets.map { WorkoutSet(++lastSetId, isDone = true, it) })

    private fun workout(id: Long, vararg exercises: WorkoutExercise, startedAt: Long = id) =
        Workout(id, "Trening $id", null, null, null, startedAt, 60, exercises.toList(), bodyWeightKg = null)

    private fun lift(weight: Double, reps: Int) = SetValues(weightKg = weight, reps = reps)

    /** Rodzaj → (wynik, poprzedni) z drugiego treningu. */
    private fun recordsOf(logType: LogType, first: SetValues, second: SetValues) =
        recordHistory(listOf(workout(2, exercise(logType, second)), workout(1, exercise(logType, first))))
            .associate { it.type to (it.value to it.previous) }

    @Test
    fun `1RM ze wzoru Wathena zgadza się z planszą J14`() {
        assertEquals(142.8, oneRepMax(122.5, 5)!!, 0.0)
        assertEquals(100.0, oneRepMax(100.0, 1)!!, 0.0)
    }

    @Test
    fun `seria ponad 10 powtórzeń nie ma 1RM`() {
        assertNull(oneRepMax(60.0, 11))
        assertNull(oneRepMax(60.0, 0))
        assertNull(oneRepMax(0.0, 5))
        assertNull(oneRepMax(null, 5))
    }

    @Test
    fun `ciężar i powtórzenia dają trzy rodzaje rekordów`() {
        assertEquals(
            mapOf(
                RecordType.WEIGHT to (102.5 to 100.0),
                RecordType.ONE_REP_MAX to (oneRepMax(102.5, 8)!! to oneRepMax(100.0, 8)!!),
                RecordType.VOLUME to (820.0 to 800.0),
            ),
            recordsOf(LogType.WEIGHT_REPS, lift(100.0, 8), lift(102.5, 8)),
        )
        // Cięższa, ale krótsza seria nie bije objętości.
        assertEquals(
            setOf(RecordType.WEIGHT),
            recordsOf(LogType.WEIGHT_REPS, lift(100.0, 8), lift(102.5, 3)).keys,
        )
    }

    @Test
    fun `każdy tryb ma swoje rekordy`() {
        fun time(seconds: Int, weight: Double? = null) = SetValues(weightKg = weight, durationSeconds = seconds)
        fun distance(meters: Int, weight: Double? = null, seconds: Int? = null) =
            SetValues(weightKg = weight, distanceM = meters, durationSeconds = seconds)
        assertEquals(mapOf(RecordType.REPS to (12.0 to 10.0)), recordsOf(LogType.REPS, SetValues(reps = 10), SetValues(reps = 12)))
        assertEquals(mapOf(RecordType.TIME to (75.0 to 60.0)), recordsOf(LogType.TIME, time(60), time(75)))
        assertEquals(
            mapOf(RecordType.WEIGHT to (24.0 to 20.0), RecordType.DISTANCE to (50.0 to 40.0)),
            recordsOf(LogType.DISTANCE_WEIGHT, distance(40, 20.0), distance(50, 24.0)),
        )
        assertEquals(
            mapOf(RecordType.WEIGHT to (12.0 to 10.0), RecordType.TIME to (40.0 to 30.0)),
            recordsOf(LogType.TIME_WEIGHT, time(30, 10.0), time(40, 12.0)),
        )
        assertEquals(
            mapOf(RecordType.DISTANCE to (5500.0 to 5000.0)),
            recordsOf(LogType.DISTANCE_TIME, distance(5000, seconds = 1500), distance(5500, seconds = 1900)),
        )
    }

    @Test
    fun `dodatkowy ciężar i powtórzenia z samą masą ciała to osobne rekordy`() {
        assertEquals(
            mapOf(RecordType.WEIGHT to (12.5 to 10.0)),
            recordsOf(LogType.LOAD_REPS, lift(10.0, 5), lift(12.5, 3)),
        )
        assertEquals(
            mapOf(RecordType.REPS to (9.0 to 8.0)),
            recordsOf(LogType.LOAD_REPS, SetValues(reps = 8), SetValues(weightKg = 0.0, reps = 9)),
        )
        // Pierwszy raz z ciężarem to punkt odniesienia, a powtórzenia z asystą się nie liczą.
        assertEquals(emptyMap<Any, Any>(), recordsOf(LogType.LOAD_REPS, SetValues(reps = 8), lift(10.0, 12)))
        assertEquals(
            emptyMap<Any, Any>(),
            recordsOf(LogType.LOAD_REPS, SetValues(reps = 8), SetValues(assistKg = 20.0, reps = 15)),
        )
    }

    @Test
    fun `remis i pierwsze wykonanie nie są rekordem`() {
        assertEquals(emptyMap<Any, Any>(), recordsOf(LogType.WEIGHT_REPS, lift(100.0, 8), lift(100.0, 8)))
        // 2,2 × 3 i 6,6 × 1 to ta sama objętość mimo zaokrągleń.
        assertEquals(false, RecordType.VOLUME in recordsOf(LogType.WEIGHT_REPS, lift(6.6, 1), lift(2.2, 3)))
        val first = workout(1, exercise(LogType.WEIGHT_REPS, lift(50.0, 8), lift(60.0, 8)))
        assertEquals(emptyList<Any>(), recordHistory(listOf(first)))
    }

    @Test
    fun `w treningu zostaje najlepsza seria a przy remisie wcześniejsza`() {
        val previous = mapOf(1L to bestsOf(LogType.WEIGHT_REPS, listOf(lift(100.0, 1))))
        val sets = exercise(LogType.WEIGHT_REPS, lift(105.0, 1), lift(110.0, 1))
        val again = exercise(LogType.WEIGHT_REPS, lift(110.0, 1))
        val record = workoutRecords(5, 5, listOf(sets, again), previous).single { it.type == RecordType.WEIGHT }
        assertEquals(sets.sets[1].id, record.setId)
        assertEquals(10.0, record.gain, 0.0)
    }

    @Test
    fun `niezatwierdzona seria nie jest rekordem`() {
        val exercise = exercise(LogType.REPS, SetValues(reps = 20))
        val pending = exercise.copy(sets = exercise.sets.map { it.copy(isDone = false) })
        assertEquals(emptyList<Any>(), workoutRecords(1, 1, listOf(pending), mapOf(1L to mapOf(RecordType.REPS to 5.0))))
    }

    @Test
    fun `zmiana starego treningu zmienia późniejsze rekordy`() {
        fun history(firstReps: Int) = recordHistory(
            listOf(20, 15, firstReps).mapIndexed { index, reps ->
                workout(3L - index, exercise(LogType.REPS, SetValues(reps = reps)))
            },
        ).map { it.workoutId to it.previous }
        assertEquals(listOf(3L to 15.0, 2L to 10.0), history(firstReps = 10))
        assertEquals(listOf(3L to 18.0), history(firstReps = 18))
        assertEquals(emptyList<Any>(), history(firstReps = 25))
    }

    @Test
    fun `najlepsze wyniki obejmują pierwsze wykonanie i datę pierwszego osiągnięcia`() {
        val workouts = listOf(
            workout(3, exercise(LogType.REPS, SetValues(reps = 12))),
            workout(2, exercise(LogType.REPS, SetValues(reps = 12)), exercise(LogType.REPS, SetValues(reps = 30), exerciseId = 2)),
            workout(1, exercise(LogType.REPS, SetValues(reps = 10))),
        )
        assertEquals(mapOf(RecordType.REPS to BestResult(12.0, startedAt = 2)), currentBests(1, workouts))
        assertEquals(emptyMap<Any, Any>(), currentBests(9, workouts))
    }

    @Test
    fun `rekordy ćwiczenia z jednego treningu są razem`() {
        val records = recordHistory(
            listOf(
                workout(3, exercise(LogType.WEIGHT_REPS, lift(110.0, 5))),
                workout(2, exercise(LogType.WEIGHT_REPS, lift(105.0, 5))),
                workout(1, exercise(LogType.WEIGHT_REPS, lift(100.0, 5))),
            ),
        ).byExercise()
        assertEquals(listOf(3L, 2L), records.map { it.first().workoutId })
        assertEquals(listOf(3, 3), records.map { it.size })
    }
}
