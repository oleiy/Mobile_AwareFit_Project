package pl.hedrzak.awarefit.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.PlanSummaryExercise
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.PlanSet
import pl.hedrzak.awarefit.domain.model.PlanSummary

class PlanSetsTest {
    @Test
    fun `jedna liczba powtórzeń wypełnia oba końce zakresu`() {
        assertEquals(PlanSet(repsMin = 8, repsMax = 8), PlanSet(repsMin = 8).normalized())
        assertEquals(PlanSet(repsMin = 8, repsMax = 8), PlanSet(repsMax = 8).normalized())
        assertEquals(PlanSet(repsMin = 6, repsMax = 8), PlanSet(repsMin = 6, repsMax = 8).normalized())
    }

    @Test
    fun `zero nie jest celem poza RIR`() {
        assertEquals(PlanSet(rir = 0), PlanSet(repsMin = 0, repsMax = 0, rir = 0, durationSeconds = 0, distanceM = 0).normalized())
    }

    @Test
    fun `zakres od większej do mniejszej jest błędem`() {
        assertTrue(PlanSet(repsMin = 10, repsMax = 8).hasRepsError)
        assertFalse(PlanSet(repsMin = 8, repsMax = 8).hasRepsError)
        assertFalse(PlanSet(repsMin = 10).hasRepsError)
        assertFalse(PlanSet(repsMin = 10, repsMax = 0).hasRepsError)
        assertFalse(PlanSet().hasRepsError)
    }

    @Test
    fun `plan liczy się w tygodniu tyle razy ile ma dni`() {
        fun plan(sets: Int, vararg days: Int) = PlanSummary(1, null, "", days.toList(), emptyList(), 1, sets)
        assertEquals(0, weeklySetCount(emptyList()))
        assertEquals(10 + 2 * 20 + 5, weeklySetCount(listOf(plan(10, 1), plan(20, 2, 5), plan(5))))
    }

    @Test
    fun `cel ćwiczenia obejmuje wszystkie serie`() {
        val target = planTarget(listOf(PlanSet(repsMin = 6, repsMax = 8, rir = 2), PlanSet(repsMin = 10), PlanSet(rir = 0)))
        assertEquals(PlanTarget(6..10, 0..2, null, null), target)
        assertEquals(PlanTarget(null, null, 45..60, 40..40), planTarget(listOf(PlanSet(durationSeconds = 60, distanceM = 40), PlanSet(durationSeconds = 45))))
    }

    @Test
    fun `czas planu to serie z przerwami, zaokrąglony do 5 minut`() {
        fun exercise(sets: Int, rest: Int) = PlanSummaryExercise(0, "", LogType.WEIGHT_REPS, List(sets) { PlanSet() }, rest)
        assertEquals(0, planDurationMinutes(emptyList()))
        assertEquals(0, planDurationMinutes(listOf(exercise(0, 180))))
        assertEquals(5, planDurationMinutes(listOf(exercise(1, 30))))
        // 4 × 4 min + 3 × 2,5 min = 23,5 min
        assertEquals(25, planDurationMinutes(listOf(exercise(4, 180), exercise(3, 90))))
    }
}
