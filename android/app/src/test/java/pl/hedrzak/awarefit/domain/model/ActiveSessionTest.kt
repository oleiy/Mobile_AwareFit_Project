package pl.hedrzak.awarefit.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActiveSessionTest {
    private fun exercise(id: Long, isDone: Boolean) =
        WorkoutExercise(id, id, "", LogType.REPS, listOf(WorkoutSet(id, isDone, SetValues())))

    private fun skipped(id: Long, isDone: Boolean = false) = exercise(id, isDone).copy(isSkipped = true)

    private fun session(vararg exercises: WorkoutExercise) =
        ActiveSession(1, null, startedAt = 0, durationSeconds = 0, runningSince = null, exercises = exercises.toList(), bodyWeightKg = null)

    @Test
    fun `po ukończeniu ćwiczenia prowadzi do następnego, a potem do pominiętych`() {
        val session = session(exercise(1, false), exercise(2, true), exercise(3, true), exercise(4, false))
        assertEquals(4L, session.nextUnfinishedExercise(afterId = 2)?.id)
        assertEquals(1L, session.nextUnfinishedExercise(afterId = 4)?.id)
        assertEquals(2, session.completedExerciseCount)
        assertNull(session(exercise(1, true)).nextUnfinishedExercise(afterId = 1))
    }

    @Test
    fun `pominięte ćwiczenie nie jest ani ukończone, ani następne`() {
        val session = session(skipped(1), exercise(2, true), skipped(3, isDone = true), exercise(4, false))
        assertEquals(4L, session.nextUnfinishedExercise(afterId = 2)?.id)
        assertEquals(4, session.currentExerciseNumber)
        assertEquals(1, session.completedExerciseCount)
        assertNull(session(skipped(1), exercise(2, true)).nextUnfinishedExercise(afterId = 2))
    }

    @Test
    fun `serie pominiętego ćwiczenia nadal się liczą`() {
        val session = session(skipped(1, isDone = true), exercise(2, false))
        assertEquals(1, session.doneSetCount)
        assertEquals(1, session.pendingSetCount)
    }
}
