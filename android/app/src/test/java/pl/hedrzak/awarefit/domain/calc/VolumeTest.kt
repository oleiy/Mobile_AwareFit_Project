package pl.hedrzak.awarefit.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet

class VolumeTest {
    private fun exercise(logType: LogType, vararg sets: SetValues, pending: SetValues? = null) = WorkoutExercise(
        id = 1,
        exerciseId = 1,
        name = "Test",
        logType = logType,
        sets = sets.map { WorkoutSet(0, isDone = true, it) } +
            listOfNotNull(pending?.let { WorkoutSet(0, isDone = false, it) }),
    )

    @Test
    fun `objętość to suma ciężaru razy powtórzenia bez niezatwierdzonych serii`() {
        val bench = exercise(
            LogType.WEIGHT_REPS,
            SetValues(weightKg = 100.0, reps = 8),
            SetValues(weightKg = 32.5, reps = 10),
            pending = SetValues(weightKg = 500.0, reps = 10),
        )
        assertEquals(ExerciseTotal.Volume(1125.0), exerciseTotal(bench, null))
    }

    @Test
    fun `tryb z masą ciała dodaje ciężar i odejmuje asystę`() {
        val pullUps = exercise(
            LogType.LOAD_REPS,
            SetValues(weightKg = 10.0, reps = 5),
            SetValues(assistKg = 20.0, reps = 10),
            SetValues(reps = 8),
        )
        assertEquals(ExerciseTotal.Volume(90.0 * 5 + 60.0 * 10 + 80.0 * 8), exerciseTotal(pullUps, 80.0))
    }

    @Test
    fun `bez pomiaru tryb z masą ciała ma same powtórzenia`() {
        val pullUps = exercise(LogType.LOAD_REPS, SetValues(weightKg = 10.0, reps = 5), SetValues(reps = 8))
        assertEquals(ExerciseTotal.Reps(13), exerciseTotal(pullUps, null))
        assertEquals(0.0, workoutVolumeKg(listOf(pullUps), null), 0.0)
    }

    @Test
    fun `asysta większa niż masa ciała nie daje ujemnej objętości`() {
        assertEquals(0.0, setVolumeKg(LogType.LOAD_REPS, SetValues(assistKg = 90.0, reps = 5), 80.0)!!, 0.0)
    }

    @Test
    fun `pozostałe tryby nie dodają kilogramów`() {
        val farmer = exercise(LogType.DISTANCE_WEIGHT, SetValues(weightKg = 40.0, distanceM = 50))
        val plank = exercise(LogType.TIME, SetValues(durationSeconds = 60), SetValues(durationSeconds = 45))
        val timed = exercise(LogType.TIME_WEIGHT, SetValues(weightKg = 20.0, durationSeconds = 30))
        val run = exercise(LogType.DISTANCE_TIME, SetValues(distanceM = 5200, durationSeconds = 1800))
        val pushUps = exercise(LogType.REPS, SetValues(reps = 20), SetValues(reps = 15))

        assertEquals(ExerciseTotal.Distance(50), exerciseTotal(farmer, 80.0))
        assertEquals(ExerciseTotal.Time(105), exerciseTotal(plank, 80.0))
        assertEquals(ExerciseTotal.Time(30), exerciseTotal(timed, 80.0))
        assertEquals(ExerciseTotal.Distance(5200), exerciseTotal(run, 80.0))
        assertEquals(ExerciseTotal.Reps(35), exerciseTotal(pushUps, 80.0))
        assertEquals(0.0, workoutVolumeKg(listOf(farmer, plank, timed, run, pushUps), 80.0), 0.0)
        assertNull(setVolumeKg(LogType.REPS, SetValues(reps = 20), 80.0))
    }

    @Test
    fun `czas treningu liczy się ze znaczników`() {
        assertEquals(12L, elapsedSeconds(0, runningSince = 1_000, now = 13_999))
        assertEquals(90L, elapsedSeconds(90, runningSince = null, now = 13_999))
        assertEquals(95L, elapsedSeconds(90, runningSince = 5_000, now = 10_000))
        assertEquals(90L, elapsedSeconds(90, runningSince = 20_000, now = 10_000))
    }
}
