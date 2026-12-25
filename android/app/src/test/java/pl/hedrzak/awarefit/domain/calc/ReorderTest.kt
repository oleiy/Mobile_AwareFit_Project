package pl.hedrzak.awarefit.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet

class ReorderTest {
    private fun exercise(id: Long, isDone: Boolean) =
        WorkoutExercise(id, id, "", LogType.REPS, listOf(WorkoutSet(id, isDone, SetValues())))

    @Test
    fun `przeniesienie w górę i w dół`() {
        val list = listOf("a", "b", "c", "d")
        assertEquals(listOf("c", "a", "b", "d"), list.moved(2, 0))
        assertEquals(listOf("b", "c", "a", "d"), list.moved(0, 2))
        assertEquals(list, list.moved(1, 1))
        assertEquals(list, list.moved(3, 4))
        assertEquals(list, list.moved(-1, 0))
    }

    @Test
    fun `ukończone ćwiczenia stoją na górze w swojej kolejności`() {
        val exercises = listOf(exercise(1, false), exercise(2, true), exercise(3, false), exercise(4, true))
        assertEquals(listOf(2L, 4L, 1L, 3L), reorderable(exercises).map { it.id })
    }

    @Test
    fun `ćwiczenia spoza nowej kolejności zostają na końcu, a usunięte znikają`() {
        assertEquals(listOf(3L, 1L, 2L, 4L), reordered(listOf(1, 2, 3, 4), order = listOf(3, 9, 1)))
    }
}
