package pl.hedrzak.awarefit.domain.calc

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.domain.model.MuscleProfile
import pl.hedrzak.awarefit.domain.model.RecordType
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet

private const val BENCH = 10L
private const val ROW = 11L

class MonthSummaryTest {
    private val zone = ZoneId.of("Europe/Warsaw")
    private val profile = MuscleProfile(
        groups = listOf(1L to "Klatka", 2L to "Plecy").map { (id, name) -> MuscleGroup(id, name, false, "") },
        groupWeights = mapOf(BENCH to mapOf(1L to 1.0), ROW to mapOf(2L to 1.0)),
    )
    private var nextId = 1L

    /** Ćwiczenie w parze z ciężarem serii. */
    private fun workout(day: String, vararg weights: Pair<Long, Double>, sets: Int = 1, reps: Int = 5) = Workout(
        id = nextId++,
        title = "Trening",
        planName = null,
        systemName = null,
        note = null,
        startedAt = LocalDate.parse(day).atTime(18, 0).atZone(zone).toInstant().toEpochMilli(),
        durationSeconds = 3600,
        exercises = weights.map { (exerciseId, kg) ->
            WorkoutExercise(
                id = nextId++,
                exerciseId = exerciseId,
                name = if (exerciseId == BENCH) "Wyciskanie" else "Wiosłowanie",
                logType = LogType.WEIGHT_REPS,
                sets = List(sets) { WorkoutSet(nextId++, isDone = true, SetValues(weightKg = kg, reps = reps)) },
            )
        },
        bodyWeightKg = null,
    )

    private fun summary(workouts: List<Workout>, month: String, today: String, goal: Int = 2) =
        monthSummary(workouts, recordHistory(workouts), profile, YearMonth.parse(month), goal, LocalDate.parse(today), zone)

    @Test
    fun `liczy tylko wybrany miesiąc`() {
        val result = summary(
            listOf(
                workout("2026-11-30", BENCH to 100.0),
                workout("2026-12-01", BENCH to 100.0, sets = 3),
                workout("2026-12-31", ROW to 50.0),
                workout("2027-01-01", BENCH to 100.0),
            ),
            "2026-12",
            today = "2027-01-05",
        )
        assertEquals(2, result.workoutCount)
        assertEquals(4, result.setCount)
        assertEquals(1750.0, result.volumeKg, 1e-9)
        assertEquals(7200L, result.durationSeconds)
        assertEquals("Klatka", result.topGroup?.group?.name)
        assertEquals(3.0, result.topGroup!!.sets, 1e-9)
        assertFalse(result.isCurrent)
    }

    @Test
    fun `najlepszy rekord to największa poprawa 1RM, także względem poprzednich miesięcy`() {
        val result = summary(
            listOf(
                workout("2026-11-10", BENCH to 100.0, ROW to 50.0),
                workout("2026-12-02", BENCH to 105.0, ROW to 60.0),
            ),
            "2026-12",
            today = "2026-12-26",
        )
        assertEquals("Wiosłowanie", result.bestRecord?.exerciseName)
        assertEquals(RecordType.ONE_REP_MAX, result.bestRecord?.type)
        // Ciężar, 1RM i objętość w dwóch ćwiczeniach.
        assertEquals(6, result.recordCount)
    }

    @Test
    fun `największy postęp porównuje najlepsze wyniki dwóch miesięcy`() {
        val result = summary(
            listOf(
                workout("2026-11-10", BENCH to 100.0, ROW to 50.0),
                // Lekki trening na początku miesiąca nie zawyża postępu.
                workout("2026-12-01", BENCH to 40.0, ROW to 50.0),
                workout("2026-12-08", BENCH to 110.0, ROW to 45.0),
            ),
            "2026-12",
            today = "2026-12-26",
        )
        assertEquals("Wyciskanie", result.bestProgress?.exerciseName)
        assertEquals(10.0, result.bestProgress!!.percent, 0.1)
    }

    @Test
    fun `postęp w samym ciężarze liczy się dopiero, gdy żadne ćwiczenie nie ma 1RM`() {
        val heavyRow = listOf(workout("2026-11-10", ROW to 50.0, reps = 12), workout("2026-12-08", ROW to 100.0, reps = 12))
        val bench = listOf(workout("2026-11-11", BENCH to 100.0), workout("2026-12-09", BENCH to 105.0))
        assertEquals("Wyciskanie", summary(heavyRow + bench, "2026-12", today = "2026-12-26").bestProgress?.exerciseName)
        val onlyRow = summary(heavyRow, "2026-12", today = "2026-12-26").bestProgress
        assertEquals(RecordType.WEIGHT, onlyRow?.type)
        assertEquals(100.0, onlyRow!!.percent, 1e-9)
    }

    @Test
    fun `trwający miesiąc porównuje z tymi samymi dniami poprzedniego`() {
        val workouts = listOf(
            workout("2026-11-03", BENCH to 100.0),
            workout("2026-11-26", BENCH to 100.0),
            workout("2026-11-28", BENCH to 100.0),
            workout("2026-12-05", BENCH to 100.0),
            workout("2026-12-06", BENCH to 100.0),
            workout("2026-12-07", BENCH to 100.0),
        )
        val current = summary(workouts, "2026-12", today = "2026-12-26")
        assertTrue(current.isCurrent)
        assertEquals(1, current.comparison?.workoutDifference)
        assertEquals(50.0, current.comparison?.volumePercent!!, 1e-9)
        val finished = summary(workouts, "2026-12", today = "2027-01-02")
        assertEquals(0, finished.comparison?.workoutDifference)
        assertNull(summary(workouts, "2026-11", today = "2026-12-26").comparison)
    }

    @Test
    fun `tydzień z celem liczy się w miesiącu, w którym się kończy`() {
        // Tydzień od poniedziałku 30 listopada do niedzieli 6 grudnia.
        val workouts = listOf(workout("2026-11-30", BENCH to 100.0), workout("2026-12-01", BENCH to 100.0))
        assertEquals(1, summary(workouts, "2026-12", today = "2026-12-26").goalWeeks)
        assertEquals(0, summary(workouts, "2026-11", today = "2026-12-26").goalWeeks)
        assertEquals(0, summary(workouts, "2026-12", today = "2026-12-26", goal = 3).goalWeeks)
    }

    @Test
    fun `miesiąc bez treningów`() {
        val result = summary(emptyList(), "2026-12", today = "2026-12-26")
        assertEquals(0, result.workoutCount)
        assertNull(result.bestRecord)
        assertNull(result.topGroup)
        assertNull(result.bestProgress)
        assertNull(result.comparison)
    }
}
