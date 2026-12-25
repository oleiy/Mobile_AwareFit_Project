package pl.hedrzak.awarefit.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.PlanSet
import pl.hedrzak.awarefit.domain.model.SetValues

class PreviousSetsTest {
    @Test
    fun `podpowiedź wypełnia tylko puste pola`() {
        val previous = SetValues(weightKg = 100.0, reps = 8, rir = 2)
        assertEquals(previous, SetValues().withHints(previous))
        assertEquals(SetValues(weightKg = 105.0, reps = 8, rir = 0), SetValues(weightKg = 105.0, rir = 0).withHints(previous))
        assertEquals(SetValues(reps = 5), SetValues(reps = 5).withHints(null))
    }

    @Test
    fun `wpisany ciężar wyklucza podpowiedź asysty`() {
        val previous = SetValues(assistKg = 20.0, reps = 8)
        assertEquals(SetValues(weightKg = 5.0, reps = 8), SetValues(weightKg = 5.0).withHints(previous))
        assertEquals(previous, SetValues().withHints(previous))
    }

    @Test
    fun `powtórzenia z poprzedniego treningu mają pierwszeństwo przed celem z planu`() {
        val previous = SetValues(weightKg = 100.0, reps = 5, rir = 1)
        assertEquals(previous, setHint(previous, null))
        assertEquals(previous.copy(rir = 2), setHint(previous, PlanSet(repsMin = 6, repsMax = 8, rir = 2)))
        // Bez historii zakres nie jest liczbą, a pojedyncza wartość z planu już tak.
        assertEquals(SetValues(rir = 2), setHint(null, PlanSet(repsMin = 6, repsMax = 8, rir = 2)))
        assertEquals(SetValues(reps = 8), setHint(null, PlanSet(repsMin = 8, repsMax = 8)))
        assertEquals(previous, setHint(previous, PlanSet(repsMin = 8, repsMax = 8)))
        assertEquals(SetValues(durationSeconds = 60), setHint(null, PlanSet(durationSeconds = 60)))
        assertEquals(previous.copy(rir = 0), setHint(previous, PlanSet(rir = 0)))
    }

    @Test
    fun `powtórzone ćwiczenie porównuje się z tym samym wystąpieniem`() {
        val previous = mapOf(1L to listOf(listOf("a1", "a2"), listOf("b1")), 2L to listOf(listOf("c1")))
        assertEquals(
            listOf(listOf("a1", "a2"), listOf("c1"), listOf("b1"), emptyList(), emptyList()),
            matchPrevious(listOf(1, 2, 1, 1, 3), previous),
        )
    }
}
