package pl.hedrzak.awarefit.domain.calc

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.BalanceStatus
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.MuscleFunction
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.domain.model.MuscleProfile
import pl.hedrzak.awarefit.domain.model.PlanSet
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.domain.model.PlanSummaryExercise
import pl.hedrzak.awarefit.domain.model.PlannedSets
import pl.hedrzak.awarefit.domain.model.SetLevel
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet

private const val CHEST = 1L
private const val SHOULDERS = 5L
private const val TRICEPS = 7L
private const val BENCH = 10L
private const val PRESS = 11L
private const val FLY = 12L

class BalanceTest {
    private val zone = ZoneId.of("Europe/Warsaw")

    private val profile = MuscleProfile(
        groups = listOf(CHEST to "Klatka", SHOULDERS to "Barki", TRICEPS to "Triceps", 9L to "Uda")
            .map { (id, name) -> MuscleGroup(id, name, isLowerBody = id == 9L, imagePath = "") },
        functions = listOf(
            MuscleFunction(1, CHEST, "przywodzenie"),
            MuscleFunction(2, CHEST, "zgięcie"),
            MuscleFunction(15, SHOULDERS, "zgięcie"),
            MuscleFunction(24, TRICEPS, "wyprost"),
        ),
        groupWeights = mapOf(
            BENCH to mapOf(CHEST to 1.0, SHOULDERS to 0.5, TRICEPS to 0.5),
            PRESS to mapOf(SHOULDERS to 1.0, TRICEPS to 0.5),
            FLY to mapOf(CHEST to 1.0),
        ),
        functionIds = mapOf(BENCH to setOf(1L), PRESS to setOf(15L), FLY to setOf(1L)),
    )

    /** Przykład z planszy I13: 4 × wyciskanie, 3 × nad głowę, 3 × rozpiętki. */
    private val push = listOf(
        PlannedSets(BENCH, "Wyciskanie", "Push A", 4),
        PlannedSets(PRESS, "Nad głowę", "Push A", 3),
        PlannedSets(FLY, "Rozpiętki", "Push A", 3),
    )

    @Test
    fun `poziom na mapie mięśni zmienia się przy 5 i 10 seriach`() {
        assertEquals(
            listOf(SetLevel.NONE, SetLevel.LOW, SetLevel.LOW, SetLevel.MEDIUM, SetLevel.MEDIUM, SetLevel.HIGH),
            listOf(0.0, 0.5, 4.5, 5.0, 9.5, 10.0).map(::setLevel),
        )
    }

    @Test
    fun `balans dnia zgadza się z planszą I13`() {
        val balance = muscleBalance(push, DAY_TARGET, profile) { it.exerciseName }
        assertEquals(10, balance.setCount)
        assertEquals(listOf(7.0, 5.0, 3.5), balance.trained.map { it.sets })
        assertEquals(
            listOf(BalanceStatus.IN_RANGE, BalanceStatus.IN_RANGE, BalanceStatus.BELOW),
            balance.trained.map { it.status },
        )
        assertEquals(listOf("Uda"), balance.skipped.map { it.group.name })
        assertEquals(2 to 4, balance.coveredCount to balance.functionCount)
        val (chest, _, triceps) = balance.trained
        assertEquals(listOf(listOf("Wyciskanie", "Rozpiętki"), emptyList()), chest.functions.map { it.sources })
        assertEquals(emptyList<String>(), chest.helperNames)
        assertEquals(listOf("Wyciskanie", "Nad głowę"), triceps.helperNames)
    }

    @Test
    fun `granice zakresu należą do zakresu`() {
        assertEquals(
            listOf(BalanceStatus.BELOW, BalanceStatus.IN_RANGE, BalanceStatus.IN_RANGE, BalanceStatus.ABOVE),
            listOf(9.5, 10.0, 20.0, 20.5).map { balanceStatus(it, WEEK_TARGET) },
        )
    }

    @Test
    fun `plan liczy się tyle razy ile ma dni a bez dnia raz`() {
        fun plan(name: String, vararg days: Int) = PlanSummary(
            1, 1, name, days.toList(), emptyList(), exerciseCount = 1, setCount = 4,
            exercises = listOf(PlanSummaryExercise(BENCH, "Wyciskanie", LogType.WEIGHT_REPS, List(4) { PlanSet() }, 60)),
        )
        val planned = listOf(plan("A", 1, 4), plan("B")).flatMap { it.weeklySets() }
        val chest = muscleBalance(planned, WEEK_TARGET, profile) { it.planName }.trained.first()
        assertEquals(12.0, chest.sets, 0.0)
        assertEquals(listOf("A", "B"), chest.functions.first().sources)
    }

    @Test
    fun `ćwiczenie bez serii niczego nie pokrywa`() {
        val balance = muscleBalance(listOf(push.first().copy(setCount = 0)), DAY_TARGET, profile) { it.exerciseName }
        assertEquals(emptyList<Any>(), balance.trained)
        assertEquals(0, balance.setCount)
        assertEquals(0, balance.skipped.sumOf { it.coveredCount })
    }

    private fun workout(day: Int, exerciseId: Long, sets: Int) = Workout(
        id = day.toLong(), title = "", planName = null, systemName = null, note = null,
        startedAt = ZonedDateTime.of(2026, 11, day, 0, 0, 0, 0, zone).toInstant().toEpochMilli(),
        durationSeconds = 60,
        exercises = listOf(
            WorkoutExercise(1, exerciseId, "", LogType.REPS, List(sets) { WorkoutSet(it.toLong(), true, SetValues(reps = 5)) }),
        ),
        bodyWeightKg = null,
    )

    @Test
    fun `siedem dni liczy się z dzisiejszym a udziały dają całość`() {
        val today = LocalDate.of(2026, 11, 19)
        val workouts = listOf(workout(19, BENCH, 4), workout(13, FLY, 2), workout(12, PRESS, 10))
        val balance = trainedBalance(workouts, profile, days = 7, today = today, zone = zone)
        // Klatka 4 + 2, barki i triceps po 2; trening z 12 listopada jest już poza oknem.
        assertEquals(listOf("Klatka" to 6.0, "Barki" to 2.0, "Triceps" to 2.0), balance.trained.map { it.group.name to it.sets })
        assertEquals(listOf(0.6, 0.2, 0.2), balance.trained.map { it.share })
        assertEquals("Uda", balance.skipped.single().group.name)
        assertNull(balance.skipped.single().lastAt)
        // Tydzień później wszystko jest pominięte, ale data ostatniego treningu zostaje.
        val later = trainedBalance(workouts, profile, days = 7, today = today.plusDays(7), zone = zone)
        assertEquals(emptyList<Any>(), later.trained)
        assertEquals(workouts.first().startedAt, later.skipped.first().lastAt)
    }

    @Test
    fun `trzydzieści dni porównuje z celem średnią tygodniową`() {
        val today = LocalDate.of(2026, 11, 30)
        val chest = trainedBalance(listOf(workout(5, FLY, 60)), profile, days = 30, today = today, zone = zone).trained.single()
        assertEquals(14.0, chest.weeklySets, 1e-9)
        assertEquals(BalanceStatus.IN_RANGE, chest.status)
    }
}
