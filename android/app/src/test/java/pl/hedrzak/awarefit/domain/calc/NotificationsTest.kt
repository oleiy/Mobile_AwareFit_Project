package pl.hedrzak.awarefit.domain.calc

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.NotificationType
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet

class NotificationsTest {
    private val zone = ZoneId.of("Europe/Warsaw")

    /** Poniedziałek. */
    private val monday = LocalDate.of(2026, 12, 21)

    private fun workout(id: Long, date: LocalDate, weightKg: Double = 50.0) = Workout(
        id = id,
        title = "Trening $id",
        planName = null,
        systemName = null,
        note = null,
        startedAt = date.atTime(18, 0).atZone(zone).toInstant().toEpochMilli(),
        durationSeconds = 60,
        exercises = listOf(
            WorkoutExercise(id, 1, "Test", LogType.WEIGHT_REPS, listOf(WorkoutSet(id, isDone = true, SetValues(weightKg = weightKg, reps = 5)))),
        ),
        bodyWeightKg = null,
    )

    private fun events(workoutId: Long, workouts: List<Workout>, goal: Int = 7) =
        workoutEvents(workoutId, workouts, goal, zone).associate { it.type to it.subject }

    /** Po jednym treningu w tygodniu, ostatni w tygodniu od [monday]. */
    private fun weekly(count: Int) = (1..count).map { workout(it.toLong(), monday.minusWeeks(count - it.toLong())) }

    @Test
    fun `ukończony trening ma liczbę własnych rekordów`() {
        val history = listOf(workout(1, monday, 50.0), workout(2, monday.plusDays(1), 60.0))
        val event = workoutEvents(2, history, 7, zone).single()
        assertEquals("Trening 2", event.subject)
        assertEquals(3, event.recordCount)
        assertEquals(2L, event.workoutId)
        assertEquals(0, workoutEvents(1, history, 7, zone).single().recordCount)
        assertTrue(workoutEvents(9, history, 7, zone).isEmpty())
    }

    @Test
    fun `gratulacje za liczbę treningów są przy 10, 25, 50, 100 i potem co 50`() {
        val reached = (1..260).filter { count ->
            // Wszystkie jednego dnia, żeby nie mieszać passy.
            NotificationType.WORKOUT_COUNT in events(1, (1..count).map { workout(it.toLong(), monday) })
        }
        assertEquals(listOf(10, 25, 50, 100, 150, 200, 250), reached)
    }

    @Test
    fun `próg passy ogłasza tylko pierwszy trening tygodnia`() {
        assertEquals("4", events(4, weekly(4))[NotificationType.STREAK])
        assertEquals(null, events(5, weekly(5))[NotificationType.STREAK])
        assertEquals(null, events(5, weekly(4) + workout(5, monday.plusDays(1)))[NotificationType.STREAK])
        val reached = (1..60).filter { NotificationType.STREAK in events(it.toLong(), weekly(it)) }
        assertEquals(listOf(4, 8, 12, 26, 52), reached)
    }

    @Test
    fun `po przerwie ten sam próg passy jest nowym zdarzeniem`() {
        fun key(workouts: List<Workout>) =
            workoutEvents(4, workouts, 7, zone).first { it.type == NotificationType.STREAK }.key
        val older = weekly(4).map { it.copy(startedAt = it.startedAt - 40L * 7 * 24 * 3600 * 1000) }
        assertTrue(key(weekly(4)) != key(older))
    }

    @Test
    fun `cel tygodnia ogłasza trening, który go domyka`() {
        val week = (0..3).map { workout(it + 1L, monday.plusDays(it.toLong())) }
        assertEquals(null, events(2, week.take(2), goal = 3)[NotificationType.WEEKLY_GOAL])
        assertEquals("3", events(3, week.take(3), goal = 3)[NotificationType.WEEKLY_GOAL])
        assertEquals(null, events(4, week, goal = 3)[NotificationType.WEEKLY_GOAL])
        // Niedziela poprzedniego tygodnia się nie liczy.
        assertEquals(null, events(2, week.take(2) + workout(9, monday.minusDays(1)), goal = 3)[NotificationType.WEEKLY_GOAL])
    }

    @Test
    fun `przypomnienie jest dziś albo, gdy godzina minęła, jutro`() {
        fun next(hour: Int, minute: Int) =
            nextReminder(ZonedDateTime.of(2026, 12, 31, hour, minute, 0, 0, zone), LocalTime.NOON).toLocalDateTime()
        assertEquals(LocalDate.of(2026, 12, 31).atTime(12, 0), next(11, 59))
        assertEquals(LocalDate.of(2027, 1, 1).atTime(12, 0), next(12, 0))
        assertEquals(LocalDate.of(2027, 1, 1).atTime(12, 0), next(20, 0))
    }
}
